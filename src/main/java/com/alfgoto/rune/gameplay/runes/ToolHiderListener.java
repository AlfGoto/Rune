package com.alfgoto.rune.gameplay.runes;

import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/** Calls {@link ToolHider#sync} when a tool can change hands, and fixes stacks that leave the inventory. */
final class ToolHiderListener implements Listener {

    private final Plugin plugin;
    private final ToolHider hider;

    ToolHiderListener(Plugin plugin, ToolHider hider) {
        this.plugin = plugin;
        this.hider = hider;
    }

    /** Runs after the event is done (the slot and the cursor are final then). */
    private void later(Player player) {
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) {
                hider.sync(player);
            }
        });
    }

    /** Another hotbar slot: the old tool shows again, the new one hides if it matches. */
    @EventHandler(ignoreCancelled = true)
    public void onHeld(PlayerItemHeldEvent event) {
        later(event.getPlayer());
    }

    /** A dropped tool never stays hidden on the ground. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        Item drop = event.getItemDrop();
        ItemStack stack = drop.getItemStack();
        if (hider.restore(stack)) {
            drop.setItemStack(stack);
        }
    }

    /** Moved, swapped, put in a chest: the player's inventory and the open chest are fixed after the click. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onClick(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player player) {
            afterInventoryChange(player, event.getView().getTopInventory());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDrag(InventoryDragEvent event) {
        if (event.getWhoClicked() instanceof Player player) {
            afterInventoryChange(player, event.getView().getTopInventory());
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player) {
            afterInventoryChange(player, event.getInventory());
        }
    }

    private void afterInventoryChange(Player player, org.bukkit.inventory.Inventory top) {
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (top != player.getInventory() && top.getType() != org.bukkit.event.inventory.InventoryType.CRAFTING) {
                hider.restoreAll(top);
            }
            if (player.isOnline()) {
                hider.sync(player);
            }
        });
    }

    /** Death drops and kept items get their real model back. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent event) {
        event.getDrops().forEach(hider::restore);
        later(event.getEntity());
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        later(event.getPlayer());
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        later(event.getPlayer());
    }

    /** A tool left hidden by a crash is fixed on join. */
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        hider.sync(event.getPlayer());
    }

    /** Nothing is saved hidden. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        hider.restoreAll(event.getPlayer());
    }
}
