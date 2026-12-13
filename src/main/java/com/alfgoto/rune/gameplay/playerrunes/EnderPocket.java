package com.alfgoto.rune.gameplay.playerrunes;

import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.LoadoutChange;
import com.alfgoto.rune.storage.ItemStackCodec;
import com.alfgoto.rune.storage.PlayerStorage;
import java.util.Arrays;
import java.util.Optional;
import java.util.function.IntUnaryOperator;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * Ender Pocket (D28): +1 ender chest row per Rank, shown as a plain chest view.
 *
 * <p>The first 27 slots are copies of the real ender chest (vanilla keeps owning them). The extra rows live in
 * {@link PlayerStorage} under {@link #KEY} (Base64, {@link ItemStackCodec}). Both are written back on every click
 * and on close, so a crash never keeps an old copy. A lowered Rank hides rows but never deletes their items.
 */
public final class EnderPocket implements Listener {

    /** Storage key of the extra rows. */
    public static final String KEY = "ender_pocket/items";

    static final int ROW = 9;
    static final int VANILLA_ROWS = 3;

    private final Plugin plugin;
    private final ActiveEffects effects;
    private final PlayerStorage storage;

    private final IntUnaryOperator rowsAtRank;

    /** {@code rowsAtRank}: the extra rows at a Rank (0 for Rank 0), from config. */
    public EnderPocket(Plugin plugin, ActiveEffects effects, PlayerStorage storage, IntUnaryOperator rowsAtRank) {
        this.plugin = plugin;
        this.effects = effects;
        this.storage = storage;
        this.rowsAtRank = rowsAtRank;
    }

    /**
     * The {@link com.alfgoto.rune.gameplay.runes.LoadoutGuard}: refuses removing or lowering the Rune while the
     * rows it would remove hold items. Nothing is ever dropped.
     */
    public Optional<Component> guard(LoadoutChange change) {
        if (change.player() == null || !PlayerRuneIds.ENDER_POCKET.equals(change.rune().id())) {
            return Optional.empty();
        }
        int keptSlots = rowsAtRank.applyAsInt(change.toRank()) * ROW;
        ItemStack[] stored = storage.get(change.player(), KEY)
                .map(ItemStackCodec::decode)
                .orElseGet(() -> new ItemStack[0]);
        for (int i = keptSlots; i < stored.length; i++) {
            if (stored[i] != null && !stored[i].getType().isAir()) {
                return Optional.of(Component.translatable("rune.ender_pocket.refuse"));
            }
        }
        return Optional.empty();
    }

    /** Marks the chest view of this Rune. */
    private static final class View implements InventoryHolder {
        private final int extraRows;
        private Inventory inventory;

        View(int extraRows) {
            this.extraRows = extraRows;
        }

        int extraRows() {
            return extraRows;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent event) {
        if (event.getInventory().getType() != InventoryType.ENDER_CHEST
                || !(event.getPlayer() instanceof Player player)) {
            return;
        }
        int extra = (int) effects.total(player, PlayerRuneIds.ENDER_POCKET);
        if (extra <= 0) {
            return;
        }
        event.setCancelled(true);
        View holder = new View(extra);
        Inventory view = Bukkit.createInventory(
                holder,
                (VANILLA_ROWS + extra) * ROW,
                Component.translatable("container.enderchest"));
        holder.inventory = view;
        view.setContents(contents(player, extra));
        // Open next tick: a new view cannot be opened inside the open event.
        Bukkit.getScheduler().runTask(plugin, () -> player.openInventory(view));
    }

    @EventHandler(ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        sync(event.getView().getTopInventory(), event.getWhoClicked());
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrag(InventoryDragEvent event) {
        sync(event.getView().getTopInventory(), event.getWhoClicked());
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player) {
            save(event.getInventory(), player);
        }
    }

    /** Saves after the click is applied. */
    private void sync(Inventory top, HumanEntity human) {
        if (top.getHolder() instanceof View && human instanceof Player player) {
            Bukkit.getScheduler().runTask(plugin, () -> save(top, player));
        }
    }

    private void save(Inventory inventory, Player player) {
        if (!(inventory.getHolder() instanceof View view)) {
            return;
        }
        ItemStack[] all = inventory.getContents();
        Inventory ender = player.getEnderChest();
        for (int i = 0; i < VANILLA_ROWS * ROW; i++) {
            ender.setItem(i, all[i]);
        }
        ItemStack[] stored = stored(player);
        int extraSlots = view.extraRows() * ROW;
        ItemStack[] merged = Arrays.copyOf(stored, Math.max(stored.length, extraSlots));
        for (int i = 0; i < extraSlots; i++) {
            merged[i] = all[VANILLA_ROWS * ROW + i];
        }
        storage.set(player.getUniqueId(), KEY, ItemStackCodec.encode(merged));
    }

    /** The 27 vanilla slots, then the visible extra slots. */
    private ItemStack[] contents(Player player, int extraRows) {
        ItemStack[] result = new ItemStack[(VANILLA_ROWS + extraRows) * ROW];
        ItemStack[] ender = player.getEnderChest().getContents();
        System.arraycopy(ender, 0, result, 0, Math.min(ender.length, VANILLA_ROWS * ROW));
        ItemStack[] stored = stored(player);
        int count = Math.min(stored.length, extraRows * ROW);
        System.arraycopy(stored, 0, result, VANILLA_ROWS * ROW, count);
        return result;
    }

    /** Every stored extra slot, including rows hidden by a lower Rank. */
    private ItemStack[] stored(Player player) {
        return storage.get(player.getUniqueId(), KEY).map(ItemStackCodec::decode).orElseGet(() -> new ItemStack[0]);
    }
}
