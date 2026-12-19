package com.alfgoto.rune.visuals.codex;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.plugin.Plugin;

/**
 * Closing a {@link RecipeView} (Esc or E) reopens the page it came from, one tick later (opening a window inside
 * a close event is unsafe). Only a close by the player counts: another window opening is left alone.
 */
final class RecipeViewListener implements Listener {

    private final Plugin plugin;

    RecipeViewListener(Plugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof RecipeView view)
                || !(event.getPlayer() instanceof Player player)
                || event.getReason() != InventoryCloseEvent.Reason.PLAYER) {
            return;
        }
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) {
                view.parent().open(player);
            }
        });
    }
}
