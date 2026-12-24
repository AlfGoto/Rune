package com.alfgoto.rune.gameplay.runes;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.destroystokyo.paper.event.player.PlayerArmorChangeEvent;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * What is active on a player: the Runes on the player, in each armor slot and in the main hand.
 *
 * <p>The Runes and Trait bindings of an item are read once and kept until the item changes (its Loadout, its
 * durability, the slot). So an event does not clone the item meta again. A Trait's Scale (Momentum, copper stage)
 * is still read live, because it changes with no change of the item.
 *
 * <p>A <b>Broken</b> piece (D44) gives no Rune and no Trait source. Fires {@link ActiveEffectsChangedEvent}
 * when the Runes or Traits of a player changed. Rebuilt on join, held slot, armor change and
 * {@link LoadoutChangeEvent}; every read also checks the slots, so a durability change is seen too.
 */
public final class ActiveEffects implements Listener {

    /** The armor slots, in the order of {@link #perPiece}. */
    public static final List<EquipmentSlot> ARMOR_SLOTS =
            List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);

    private static final List<EquipmentSlot> SLOTS = List.of(
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.HAND);

    /** What one item gives, without its Scales: the part that is cached. */
    private record Piece(List<Stacking.Source> runes, List<TraitBinding> bindings) {
        static final Piece EMPTY = new Piece(List.of(), List.of());
    }

    /** A cached item: a copy of the stack it was read from (null when empty), and what it gives. */
    private record Cached(ItemStack key, Piece piece) {}

    private static final class Snapshot {
        List<Stacking.Source> playerSources = List.of();
        final Map<EquipmentSlot, Cached> slots = new EnumMap<>(EquipmentSlot.class);
        /** The hotbar (0-8) and the offhand (40), for Allay Runes. */
        final Map<Integer, Cached> hotbar = new ConcurrentHashMap<>();
    }

    /** More sources for an item, from what the player does right now (a Rune that is on while they stand still). */
    @FunctionalInterface
    public interface LiveSources {
        /** The sources to add to {@code installed}, the sources of {@code item}. */
        List<Stacking.Source> of(Player player, ItemStack item, List<Stacking.Source> installed);
    }

    private final List<LiveSources> live = new CopyOnWriteArrayList<>();
    private final Plugin plugin;
    private final PlayerLoadout playerLoadout;
    private final ToolLoadout toolLoadout;
    private final Predicate<ItemStack> isBroken;
    private final Map<UUID, Snapshot> snapshots = new ConcurrentHashMap<>();
    private final java.util.Set<UUID> quiet = ConcurrentHashMap.newKeySet();

    public ActiveEffects(
            Plugin plugin, PlayerLoadout playerLoadout, ToolLoadout toolLoadout, Predicate<ItemStack> isBroken) {
        this.plugin = plugin;
        this.playerLoadout = playerLoadout;
        this.toolLoadout = toolLoadout;
        this.isBroken = isBroken;
    }

    /** Every source on the player and in the armor they wear (not the held tool). */
    public List<Stacking.Source> sources(Player player) {
        Snapshot snapshot = snapshot(player);
        List<Stacking.Source> sources = new ArrayList<>(snapshot.playerSources);
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            sources.addAll(sourcesOf(player, snapshot, slot));
        }
        return sources;
    }

    /** The stacked value of {@code effectId} on the player and their armor (not the held tool). */
    public double total(Player player, String effectId) {
        return Stacking.total(effectId, sources(player));
    }

    /** The stacked value of {@code effectId} in each armor slot (0 for an empty or Broken slot). */
    public Map<EquipmentSlot, Double> perPiece(Player player, String effectId) {
        Snapshot snapshot = snapshot(player);
        Map<EquipmentSlot, Double> values = new EnumMap<>(EquipmentSlot.class);
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            values.put(slot, Stacking.total(effectId, sourcesOf(player, snapshot, slot)));
        }
        return values;
    }

    /** The sources of the tool in the main hand (empty for air or a Broken tool). */
    public List<Stacking.Source> tool(Player player) {
        return sourcesOf(player, snapshot(player), EquipmentSlot.HAND);
    }

    /** {@link #tool} without the {@link #addLive live} sources: what the item itself holds. */
    public List<Stacking.Source> installedTool(Player player) {
        Cached cached = snapshot(player).slots.get(EquipmentSlot.HAND);
        if (cached == null || cached.piece() == Piece.EMPTY) {
            return List.of();
        }
        return installedOf(player, cached, player.getInventory().getItem(EquipmentSlot.HAND));
    }

    /** Every read of an item's sources also gets what {@code sources} adds. Nothing is cached. */
    public void addLive(LiveSources sources) {
        live.add(sources);
    }

    /** A tool in the hotbar or offhand that gives sources: its inventory slot (0-8, or 40 for the offhand). */
    public record HotbarTool(int slot, List<Stacking.Source> sources) {}

    /** Inventory slot of the offhand. */
    public static final int OFFHAND_SLOT = 40;

    private static final List<Integer> HOTBAR_SLOTS = List.of(0, 1, 2, 3, 4, 5, 6, 7, 8, OFFHAND_SLOT);

    /** Every Rune Tool in the hotbar or offhand (never a Broken one) with its sources. Cached, no inventory scan. */
    public List<HotbarTool> hotbar(Player player) {
        Snapshot snapshot = snapshot(player);
        List<HotbarTool> tools = new ArrayList<>();
        for (int slot : HOTBAR_SLOTS) {
            Cached cached = snapshot.hotbar.get(slot);
            if (cached != null && cached.piece() != Piece.EMPTY) {
                tools.add(new HotbarTool(slot, sourcesOf(player, cached, slot)));
            }
        }
        return tools;
    }

    /**
     * The hotbar tool an Allay Rune works from (D34, Alfred 2026-12-13): the one with the highest value of
     * {@code effectId}. Ranks never add up across tools. A tie: the held tool, then the lowest slot.
     */
    public Optional<HotbarTool> allayTool(Player player, String effectId) {
        int held = player.getInventory().getHeldItemSlot();
        HotbarTool best = null;
        double bestValue = 0;
        for (HotbarTool tool : hotbar(player)) {
            double value = Stacking.total(effectId, tool.sources());
            if (value <= 0) {
                continue;
            }
            if (best == null || value > bestValue || (value == bestValue && tool.slot() == held && best.slot() != held)) {
                best = tool;
                bestValue = value;
            }
        }
        return Optional.ofNullable(best);
    }

    private List<Stacking.Source> sourcesOf(Player player, Snapshot snapshot, EquipmentSlot slot) {
        Cached cached = snapshot.slots.get(slot);
        if (cached == null || cached.piece() == Piece.EMPTY) {
            return List.of();
        }
        return sourcesOf(player, cached, slot);
    }

    private List<Stacking.Source> sourcesOf(Player player, Cached cached, EquipmentSlot slot) {
        return sourcesOf(player, cached, player.getInventory().getItem(slot));
    }

    private List<Stacking.Source> sourcesOf(Player player, Cached cached, int slot) {
        return sourcesOf(player, cached, player.getInventory().getItem(slot));
    }

    private List<Stacking.Source> sourcesOf(Player player, Cached cached, ItemStack stack) {
        List<Stacking.Source> installed = installedOf(player, cached, stack);
        List<Stacking.Source> sources = new ArrayList<>(installed);
        for (LiveSources more : live) {
            sources.addAll(more.of(player, stack, installed));
        }
        return sources;
    }

    private List<Stacking.Source> installedOf(Player player, Cached cached, ItemStack stack) {
        // Trait bindings first, then the installed Runes (same order as ToolLoadout.sources).
        List<Stacking.Source> sources = new ArrayList<>();
        for (TraitBinding binding : cached.piece().bindings()) {
            sources.add(binding.source(player, stack));
        }
        sources.addAll(cached.piece().runes());
        return sources;
    }

    // --- cache ---

    /** The snapshot of {@code player}, with every slot that no longer matches read again. */
    private Snapshot snapshot(Player player) {
        Snapshot snapshot = snapshots.get(player.getUniqueId());
        if (snapshot == null) {
            snapshot = new Snapshot();
            snapshot.playerSources = playerLoadout.sources(player.getUniqueId());
            snapshots.put(player.getUniqueId(), snapshot);
            refreshSlots(player, snapshot);
            fireChanged(player);
            return snapshot;
        }
        if (refreshSlots(player, snapshot)) {
            fireChanged(player);
        }
        return snapshot;
    }

    /** Reads again every slot that changed. Returns whether what the player has changed. */
    private boolean refreshSlots(Player player, Snapshot snapshot) {
        boolean changed = false;
        for (EquipmentSlot slot : SLOTS) {
            ItemStack stack = player.getInventory().getItem(slot);
            Cached old = snapshot.slots.get(slot);
            if (old != null && sameItem(old.key(), stack)) {
                continue;
            }
            Piece piece = read(stack);
            boolean empty = stack == null || stack.getType().isAir();
            snapshot.slots.put(slot, new Cached(empty ? null : stack.clone(), piece));
            changed |= old == null ? piece != Piece.EMPTY : !old.piece().equals(piece);
        }
        for (int slot : HOTBAR_SLOTS) {
            ItemStack stack = player.getInventory().getItem(slot);
            Cached old = snapshot.hotbar.get(slot);
            if (old != null && sameItem(old.key(), stack)) {
                continue;
            }
            Piece piece = read(stack);
            boolean empty = stack == null || stack.getType().isAir();
            snapshot.hotbar.put(slot, new Cached(empty ? null : stack.clone(), piece));
            changed |= old == null ? piece != Piece.EMPTY : !old.piece().equals(piece);
        }
        return changed;
    }

    private static boolean sameItem(ItemStack key, ItemStack stack) {
        boolean stackEmpty = stack == null || stack.getType().isAir();
        if (key == null || stackEmpty) {
            return key == null && stackEmpty;
        }
        return key.isSimilar(stack);
    }

    private Piece read(ItemStack stack) {
        if (stack == null || stack.getType().isAir() || isBroken.test(stack)) {
            return Piece.EMPTY;
        }
        return new Piece(toolLoadout.installedSources(stack), toolLoadout.traitBindings(stack));
    }

    private void fireChanged(Player player) {
        if (quiet.contains(player.getUniqueId())) {
            return;
        }
        plugin.getServer().getPluginManager().callEvent(new ActiveEffectsChangedEvent(player));
    }

    /**
     * While {@code on}, a change of the player's slots fires no {@link ActiveEffectsChangedEvent} (the Allay swaps a
     * hotbar tool into the main hand for one break). Turning it off reads the slots once, still silent: the swap is
     * put back, so nothing changed for the player.
     */
    public void quiet(Player player, boolean on) {
        if (on) {
            quiet.add(player.getUniqueId());
            return;
        }
        Snapshot snapshot = snapshots.get(player.getUniqueId());
        if (snapshot != null) {
            refreshSlots(player, snapshot);
        }
        quiet.remove(player.getUniqueId());
    }

    /** Reads the player Runes and every slot again; fires the event when something changed. */
    public void refresh(Player player) {
        Snapshot snapshot = snapshots.get(player.getUniqueId());
        if (snapshot == null) {
            snapshot(player);
            return;
        }
        List<Stacking.Source> playerSources = playerLoadout.sources(player.getUniqueId());
        boolean changed = !playerSources.equals(snapshot.playerSources);
        snapshot.playerSources = playerSources;
        changed |= refreshSlots(player, snapshot);
        if (changed) {
            fireChanged(player);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        snapshots.remove(event.getPlayer().getUniqueId());
        snapshot(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        snapshots.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onHeld(PlayerItemHeldEvent event) {
        // The event comes before the switch: read the slot on the next tick.
        Player player = event.getPlayer();
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) {
                refresh(player);
            }
        });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onItemDamage(PlayerItemDamageEvent event) {
        // The event comes before the damage: read again on the next tick, so Broken is signalled when it happens.
        Player player = event.getPlayer();
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) {
                refresh(player);
            }
        });
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onArmorChange(PlayerArmorChangeEvent event) {
        refresh(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onLoadoutChange(LoadoutChangeEvent event) {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            refresh(player);
        }
    }
}
