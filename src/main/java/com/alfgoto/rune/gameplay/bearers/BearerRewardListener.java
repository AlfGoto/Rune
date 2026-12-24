package com.alfgoto.rune.gameplay.bearers;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.event.world.EntitiesUnloadEvent;

/** Writes down who hurt a Bearer and pays them when it dies. */
final class BearerRewardListener implements Listener {

    private final BearerReward reward;

    BearerRewardListener(BearerReward reward) {
        this.reward = reward;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!RuneBearers.isBearer(event.getEntity()) || event.getFinalDamage() <= 0) {
            return;
        }
        if (event instanceof EntityDamageByEntityEvent byEntity) {
            reward.hurt(event.getEntity(), byEntity.getDamager(), null);
            return;
        }
        // Fire wounds have no damager: Burning sets the killer (Paper) before they hurt.
        Player credited = event.getEntity() instanceof LivingEntity living ? living.getKiller() : null;
        reward.hurt(event.getEntity(), null, credited);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(EntityDeathEvent event) {
        reward.died(event.getEntity());
    }

    @EventHandler
    public void onUnload(EntitiesUnloadEvent event) {
        event.getEntities().forEach(reward::forget);
    }

    /** Despawn and other removals. Death runs first, so {@code died} has already paid and cleared the entry. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onRemove(EntityRemoveEvent event) {
        reward.forget(event.getEntity());
    }
}
