package com.alfgoto.rune.gameplay.allay;

import com.alfgoto.rune.gameplay.runes.ActiveEffectsChangedEvent;
import org.bukkit.entity.Entity;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.event.entity.EntityBreedEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.player.PlayerBucketEntityEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.entity.PlayerLeashEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/** Spawns, removes and protects the Allay (D36): never hurt, leashed, captured, fed items or duplicated. */
public final class AllayListener implements Listener {

    private final AllayService service;

    public AllayListener(AllayService service) {
        this.service = service;
    }

    @EventHandler
    public void onChanged(ActiveEffectsChangedEvent event) {
        service.sync(event.player());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        service.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDamage(EntityDamageEvent event) {
        cancelIfAllay(event.getEntity(), event);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeath(EntityDeathEvent event) {
        if (service.isServiceAllay(event.getEntity())) {
            event.getDrops().clear();
            event.setDroppedExp(0);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEntityEvent event) {
        cancelIfAllay(event.getRightClicked(), event);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteractAt(PlayerInteractAtEntityEvent event) {
        cancelIfAllay(event.getRightClicked(), event);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onLeash(PlayerLeashEntityEvent event) {
        cancelIfAllay(event.getEntity(), event);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onBucket(PlayerBucketEntityEvent event) {
        cancelIfAllay(event.getEntity(), event);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onBreed(EntityBreedEvent event) {
        if (service.isServiceAllay(event.getEntity())
                || service.isServiceAllay(event.getMother())
                || service.isServiceAllay(event.getFather())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPickup(EntityPickupItemEvent event) {
        cancelIfAllay(event.getEntity(), event);
    }

    /** A marked Allay that comes back with a chunk is a leftover: the registered one is never reloaded. */
    @EventHandler
    public void onEntitiesLoad(EntitiesLoadEvent event) {
        for (Entity entity : event.getEntities()) {
            service.removeIfOrphan(entity);
        }
    }

    private void cancelIfAllay(Entity entity, Cancellable event) {
        if (service.isServiceAllay(entity)) {
            event.setCancelled(true);
        }
    }
}
