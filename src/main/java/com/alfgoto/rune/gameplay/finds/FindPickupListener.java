package com.alfgoto.rune.gameplay.finds;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.persistence.PersistentDataType;

/** Fires a {@link FindPickupEvent} when a player picks a new Find up (only a Find from a dig). */
public final class FindPickupListener implements Listener {

    private final FindRegistry finds;
    private final ItemRegistry items;

    public FindPickupListener(FindRegistry finds, ItemRegistry items) {
        this.finds = finds;
        this.items = items;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (!isNewFind(event.getItem())) {
            return; // own, thrown, death and dispenser drops are not new Finds (drop-and-pickup exploit)
        }
        var stack = event.getItem().getItemStack();
        items.of(stack)
                .filter(item -> finds.isFind(item.id()))
                .ifPresent(item -> player.getServer()
                        .getPluginManager()
                        .callEvent(new FindPickupEvent(player, item.id(), stack.clone())));
    }

    /** Only a Find from a dig counts. Thrown Finds give nothing (two players could pass one back and forth). */
    private static boolean isNewFind(Item entity) {
        return entity.getPersistentDataContainer().has(FindDropListener.NATURAL, PersistentDataType.BYTE);
    }
}
