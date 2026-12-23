package com.alfgoto.rune.foundations.triggers;

import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

/**
 * Turns Paper events into Rune events.
 *
 * <p>{@link BlockBreakEvent} is only fired for players, so TNT and creepers never reach Rune events.
 */
public final class Triggers implements Listener {

    private final Server server;
    private BreakCause forcedCause;
    private final List<Predicate<ItemStack>> offHandItems = new CopyOnWriteArrayList<>();
    private final List<BiPredicate<Player, ItemStack>> clickUses = new CopyOnWriteArrayList<>();
    private final Map<UUID, Integer> lastClick = new HashMap<>();
    private static final int MAX_ORIGINS = 512;
    /** The origin of recent breaks by block. Nested breaks (area effects) cannot overwrite the outer block. */
    private final Map<Block, BlockOrigin> origins = new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Block, BlockOrigin> eldest) {
            return size() > MAX_ORIGINS;
        }
    };
    private Function<Block, Set<BlockTag>> tagSource = block -> Set.of();
    private BiPredicate<BlockData, Set<BlockTag>> mayMultiply = (data, tags) -> true;

    public Triggers(Server server) {
        this.server = server;
    }

    /**
     * Runs {@code action} (e.g. a Rune effect that breaks blocks for a player). Player breaks made inside are
     * tagged {@link BreakCause#EFFECT}.
     */
    public void asEffect(Runnable action) {
        as(BreakCause.EFFECT, action);
    }

    /** Like {@link #asEffect(Runnable)}, with the cause the breaks made inside are tagged with. */
    public void as(BreakCause cause, Runnable action) {
        BreakCause previous = forcedCause;
        forcedCause = cause;
        try {
            action.run();
        } finally {
            forcedCause = previous;
        }
    }

    /** The cause the breaks made right now are forced to (see {@link #as}), or null outside an effect. */
    public BreakCause forcedCause() {
        return forcedCause;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        ItemStack item = event.getPlayer().getInventory().getItemInMainHand();
        BlockOrigin origin = snapshot(event.getBlock());
        origins.put(event.getBlock(), origin);
        call(new RuneBlockBreakEvent(event.getPlayer(), event.getBlock(), causeOf(item), item, origin));
    }

    /**
     * The origin of the block a player just broke. Drop listeners read it in the drop event, which comes after the
     * break event and after every nested break an area effect made. A block never snapshotted counts as natural.
     */
    public BlockOrigin originOf(Block block) {
        return origins.getOrDefault(block, BlockOrigin.NATURAL);
    }

    /** Where the tags come from (Block Tracking sets it: Triggers is enabled before it). */
    public void useTags(Function<Block, Set<BlockTag>> source) {
        this.tagSource = source;
    }

    /** The one rule behind {@link BlockOrigin#mayMultiply()} (Jobs sets it: {@code BlockXpRules}). */
    public void useMayMultiply(BiPredicate<BlockData, Set<BlockTag>> rule) {
        this.mayMultiply = rule;
    }

    /** How a block came to be right now: its tags and the one drop-multiplier rule. */
    public BlockOrigin snapshot(Block block) {
        BlockData data = block.getBlockData();
        // A two-block plant keeps its tags on the lower half.
        Block tagged = data instanceof Bisected bisected && bisected.getHalf() == Bisected.Half.TOP
                ? block.getRelative(BlockFace.DOWN)
                : block;
        Set<BlockTag> tags = tagSource.apply(tagged);
        return new BlockOrigin(tags, mayMultiply.test(data, tags));
    }

    /**
     * Adds an item that has its own right-click use (a Rune Cache, a Blueprint...). With it in the off-hand, a
     * right-click fires no {@link RuneClickEvent}. Vanilla items are in {@link OffHandPriority}.
     */
    public void addOffHandItem(Predicate<ItemStack> item) {
        offHandItems.add(item);
    }

    /**
     * Adds a check for "this tool has something to fire on right-click" (an Active Rune, a click Trait). When one
     * is true, a right-click on a block that is not interactable cancels the vanilla action (no log stripped by
     * accident), even while the skill is on cooldown.
     */
    public void addClickUse(BiPredicate<Player, ItemStack> use) {
        clickUses.add(use);
    }

    /**
     * Right-click, in air or on a block, fires one {@link RuneClickEvent}. Nothing fires when the off-hand item has
     * its own use, or when the block is interactable (chest, door...). Sneaking = plain tool: nothing fires and
     * vanilla comes back (Shift + right-click strips, paths, tills). A bow-like weapon, a trident and a fishing rod
     * are the exception: they fire on sneak + right-click only, and plain right-click draws, throws or casts. A trident
     * with a skill does not throw on sneak + right-click. Paper can send a block
     * and an air interact for one click, so one tick fires at most one event. Off-hand ammo of the main-hand weapon
     * ({@link OffHandPriority#isAmmo}) does not stop the skill.
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            keepAmmo(event);
            return;
        }
        Action action = event.getAction();
        boolean block = action == Action.RIGHT_CLICK_BLOCK;
        if (!block && action != Action.RIGHT_CLICK_AIR) {
            return;
        }
        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItemInMainHand();
        // Bows and rods are the exception: right-click is their use, so their skills fire on sneak + right-click.
        boolean sneakFires = firesOnSneak(item);
        if (player.isSneaking() != sneakFires) {
            return;
        }
        ItemStack offHand = player.getInventory().getItemInOffHand();
        if (OffHandPriority.hasOwnUse(item, offHand) || offHandItems.stream().anyMatch(own -> own.test(offHand))) {
            return;
        }
        if (block) {
            Block clicked = event.getClickedBlock();
            if (clicked == null || clicked.getType().isInteractable()) {
                return;
            }
        }
        if (block && !sneakFires && clickUses.stream().anyMatch(use -> use.test(player, item))) {
            event.setUseInteractedBlock(Event.Result.DENY);
            event.setUseItemInHand(Event.Result.DENY);
        }
        // A trident's skill takes the place of the throw.
        if (item.getType() == Material.TRIDENT && clickUses.stream().anyMatch(use -> use.test(player, item))) {
            event.setUseItemInHand(Event.Result.DENY);
        }
        int tick = server.getCurrentTick();
        Integer last = lastClick.put(player.getUniqueId(), tick);
        if (last != null && last == tick) {
            return;
        }
        call(new RuneClickEvent(player, ClickType.RIGHT, item));
    }

    /**
     * Off-hand ammo of the main-hand weapon (a crossbow's rockets) is only loaded by the weapon, never used itself:
     * no right-click launches it from the off-hand.
     */
    private void keepAmmo(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_BLOCK && action != Action.RIGHT_CLICK_AIR) {
            return;
        }
        PlayerInventory inventory = event.getPlayer().getInventory();
        if (OffHandPriority.isAmmo(inventory.getItemInMainHand(), inventory.getItemInOffHand())) {
            event.setUseItemInHand(Event.Result.DENY);
        }
    }

    /**
     * Items whose right-click is already their use: bow-like weapons (bow, crossbow, wand: a blaze rod base),
     * tridents and fishing rods. Their skills fire on sneak + right-click.
     */
    private static boolean firesOnSneak(ItemStack item) {
        return item.getType() == Material.BOW
                || item.getType() == Material.CROSSBOW
                || item.getType() == Material.BLAZE_ROD
                || item.getType() == Material.TRIDENT
                || item.getType() == Material.FISHING_ROD;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        lastClick.remove(event.getPlayer().getUniqueId());
    }

    private BreakCause causeOf(ItemStack item) {
        if (forcedCause != null) {
            return forcedCause;
        }
        return item.getType().isAir() ? BreakCause.HAND : BreakCause.TOOL;
    }

    private void call(Event event) {
        server.getPluginManager().callEvent(event);
    }
}
