package com.alfgoto.rune.visuals.menu;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

/**
 * Click protection. While a {@link Menu} is open, every click and drag is cancelled, in the menu
 * and in the player's own inventory, so nothing can be taken out, put in or shift-clicked.
 */
final class MenuListener implements Listener {

    @EventHandler(priority = EventPriority.HIGH)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof Menu menu)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getClickedInventory() == event.getView().getTopInventory()) {
            menu.click(player, event.getSlot());
        } else if (event.getClickedInventory() == event.getView().getBottomInventory()
                && (event.getClick().isLeftClick() || event.getClick().isRightClick())) {
            menu.clickPlayerInventory(player, event.getCurrentItem());
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof Menu) {
            event.setCancelled(true);
        }
    }
}
