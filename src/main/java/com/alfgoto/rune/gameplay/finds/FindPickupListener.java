package com.alfgoto.rune.gameplay.finds;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.plugin.Plugin;

/** Fires a {@link FindPickupEvent} when a player picks a Find up. */
public final class FindPickupListener implements Listener {

    private final FindRegistry finds;
    private final ItemRegistry items;

    private final Plugin plugin;
    private final Map<UUID, Location> dying = new HashMap<>();

    public FindPickupListener(FindRegistry finds, ItemRegistry items, Plugin plugin) {
        this.finds = finds;
        this.items = items;
        this.plugin = plugin;
    }

    /** Death drops have no thrower: remember where the player died, so their drops can be marked as theirs. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent event) {
        UUID id = event.getEntity().getUniqueId();
        dying.put(id, event.getEntity().getLocation());
        plugin.getServer().getScheduler().runTask(plugin, () -> dying.remove(id)); // drops spawn in this same tick
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDropSpawn(ItemSpawnEvent event) {
        var item = event.getEntity();
        if (item.getThrower() != null || dying.isEmpty()) {
            return;
        }
        var at = item.getLocation();
        dying.forEach((id, where) -> {
            if (where.getWorld().equals(at.getWorld()) && where.distanceSquared(at) <= 9) {
                item.setThrower(id); // own death drop: no new Find when the player picks it back up
            }
        });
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
