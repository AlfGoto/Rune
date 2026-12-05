package com.alfgoto.rune.gameplay.finds;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;

/** Fires a {@link FindPickupEvent} when a player picks a Find up. */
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
        if (player.getUniqueId().equals(event.getItem().getThrower())) {
            return; // a Find the player dropped themselves is not a new Find (drop-and-pickup exploit)
        }
        var stack = event.getItem().getItemStack();
        items.of(stack)
                .filter(item -> finds.isFind(item.id()))
                .ifPresent(item -> player.getServer()
                        .getPluginManager()
                        .callEvent(new FindPickupEvent(player, item.id(), stack.clone())));
    }
}
