package com.alfgoto.rune.gameplay.woodcutting;

import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import org.bukkit.Location;
import org.bukkit.Tag;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * Canopy Stride: while the player holds a Rune Tool with the Rune and stands on leaves or logs, their move
 * speed goes up. It is a temporary modifier on the movement speed, replaced whenever the player changes
 * block or item.
 */
final class CanopyListener implements Listener {

    private static final String LAYER = "canopy_stride";

    private final Plugin plugin;
    private final ItemRegistry items;
    private final ActiveEffects active;
    private final AttributeLayers layers;

    CanopyListener(Plugin plugin, ItemRegistry items, ActiveEffects active) {
        this.plugin = plugin;
        this.items = items;
        this.active = active;
        this.layers = new AttributeLayers(plugin);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (!event.hasChangedBlock()) {
            return;
        }
        Player player = event.getPlayer();
        refresh(player, event.getTo());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHeld(PlayerItemHeldEvent event) {
        // The held slot changes after this event: refresh one tick later, when the new tool is in the main hand.
        later(event.getPlayer());
    }

    // The axe can leave the main hand without a held-slot change. Refresh one tick later, once the item moved.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        later(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSwap(PlayerSwapHandItemsEvent event) {
        later(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player player) {
            later(player);
        }
    }

    private void later(Player player) {
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) {
                refresh(player, player.getLocation());
            }
        });
    }

    private void refresh(Player player, Location at) {
        ItemStack tool = player.getInventory().getItemInMainHand();
        double percent = 0;
        if (tool != null && items.of(tool).isPresent()) {
            Block below = at.getBlock().getRelative(BlockFace.DOWN);
            if (Tag.LEAVES.isTagged(below.getType()) || Tag.LOGS.isTagged(below.getType())) {
                percent = Math.max(0, Stacking.total(LeafRules.CANOPY_STRIDE, active.tool(player)));
            }
        }
        layers.set(
                player, Attribute.MOVEMENT_SPEED, LAYER, percent / 100, AttributeModifier.Operation.MULTIPLY_SCALAR_1);
    }
}
