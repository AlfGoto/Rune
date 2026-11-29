package com.alfgoto.rune.foundations.triggers;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import org.bukkit.Server;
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

/**
 * Turns Paper events into Rune events.
 *
 * <p>{@link BlockBreakEvent} is only fired for players, so TNT and creepers never reach Rune events.
 */
public final class Triggers implements Listener {

    private final Server server;
    private boolean effectBreak;
    private final List<Predicate<ItemStack>> offHandItems = new CopyOnWriteArrayList<>();
    private final List<BiPredicate<Player, ItemStack>> clickUses = new CopyOnWriteArrayList<>();
    private final Map<UUID, Integer> lastClick = new HashMap<>();

    public Triggers(Server server) {
        this.server = server;
    }

    /**
     * Runs {@code action} (e.g. a Rune effect that breaks blocks for a player). Player breaks made inside are
     * tagged {@link BreakCause#EFFECT}.
     */
    public void asEffect(Runnable action) {
        boolean previous = effectBreak;
        effectBreak = true;
        try {
            action.run();
        } finally {
            effectBreak = previous;
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        ItemStack item = event.getPlayer().getInventory().getItemInMainHand();
        call(new RuneBlockBreakEvent(event.getPlayer(), event.getBlock(), causeOf(item), item));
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
     * its own use, when the block is interactable (chest, door...), or when sneaking (sneaking = plain tool:
     * no skill, and the vanilla action comes back: Shift + right-click strips, paths, tills). Without Shift, a tool
     * with something to fire never strips, paths or tills. Paper can send a block and an air interact for one
     * click, so one tick fires at most one event.
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Action action = event.getAction();
        boolean block = action == Action.RIGHT_CLICK_BLOCK;
        if (!block && action != Action.RIGHT_CLICK_AIR) {
            return;
        }
        Player player = event.getPlayer();
        if (player.isSneaking()) {
            return;
        }
        ItemStack offHand = player.getInventory().getItemInOffHand();
        if (OffHandPriority.hasOwnUse(offHand) || offHandItems.stream().anyMatch(item -> item.test(offHand))) {
            return;
        }
        if (block) {
            Block clicked = event.getClickedBlock();
            if (clicked == null || clicked.getType().isInteractable()) {
                return;
            }
        }
        ItemStack item = player.getInventory().getItemInMainHand();
        if (block && clickUses.stream().anyMatch(use -> use.test(player, item))) {
            event.setUseInteractedBlock(Event.Result.DENY);
            event.setUseItemInHand(Event.Result.DENY);
        }
        int tick = server.getCurrentTick();
        Integer last = lastClick.put(player.getUniqueId(), tick);
        if (last != null && last == tick) {
            return;
        }
        call(new RuneClickEvent(player, ClickType.RIGHT, item));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        lastClick.remove(event.getPlayer().getUniqueId());
    }

    private BreakCause causeOf(ItemStack item) {
        if (effectBreak) {
            return BreakCause.EFFECT;
        }
        return item.getType().isAir() ? BreakCause.HAND : BreakCause.TOOL;
    }

    private void call(Event event) {
        server.getPluginManager().callEvent(event);
    }
}
