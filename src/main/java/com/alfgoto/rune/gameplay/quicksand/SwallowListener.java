package com.alfgoto.rune.gameplay.quicksand;

import org.bukkit.entity.Entity;
import org.bukkit.entity.EvokerFangs;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.AreaEffectCloudApplyEvent;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.entity.ExplosionPrimeEvent;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.event.world.EntitiesUnloadEvent;

/**
 * Under the ground there is no damage in or out, and a swallowed mob is never saved away: chunk unload and load give
 * it back. LOWEST priority, so every other listener already sees the event cancelled.
 */
final class SwallowListener implements Listener {

    private final Swallows swallows;

    SwallowListener(Swallows swallows) {
        this.swallows = swallows;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDamage(EntityDamageEvent event) {
        // /kill still works.
        boolean under = Swallows.isSwallowed(event.getEntity())
                && event.getCause() != EntityDamageEvent.DamageCause.KILL;
        if (under || (event instanceof EntityDamageByEntityEvent hit && fromUnder(hit.getDamager()))) {
            event.setCancelled(true);
        }
    }

    private static boolean fromUnder(Entity damager) {
        if (damager instanceof Projectile projectile && projectile.getShooter() instanceof Entity shooter) {
            return Swallows.isSwallowed(shooter);
        }
        if (damager instanceof EvokerFangs fangs && fangs.getOwner() != null) {
            return Swallows.isSwallowed(fangs.getOwner());
        }
        return Swallows.isSwallowed(damager);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onExplosion(ExplosionPrimeEvent event) {
        if (Swallows.isSwallowed(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onShoot(ProjectileLaunchEvent event) {
        if (event.getEntity().getShooter() instanceof Entity shooter && Swallows.isSwallowed(shooter)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onTarget(EntityTargetEvent event) {
        if (event.getTarget() != null
                && (Swallows.isSwallowed(event.getEntity()) || Swallows.isSwallowed(event.getTarget()))) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onCombust(EntityCombustEvent event) {
        if (Swallows.isSwallowed(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onSplash(PotionSplashEvent event) {
        event.getAffectedEntities().stream()
                .filter(Swallows::isSwallowed)
                .toList()
                .forEach(mob -> event.setIntensity(mob, 0));
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onCloud(AreaEffectCloudApplyEvent event) {
        event.getAffectedEntities().removeIf(Swallows::isSwallowed);
    }

    @EventHandler
    public void onDeath(EntityDeathEvent event) {
        swallows.forget(event.getEntity());
    }

    /** Before the chunk is saved. */
    @EventHandler
    public void onUnload(EntitiesUnloadEvent event) {
        event.getEntities().forEach(swallows::release);
    }

    /** Saved while under (a crash after an autosave): back to normal. */
    @EventHandler
    public void onLoad(EntitiesLoadEvent event) {
        event.getEntities().forEach(swallows::release);
    }
}
