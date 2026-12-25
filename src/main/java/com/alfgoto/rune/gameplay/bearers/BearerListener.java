package com.alfgoto.rune.gameplay.bearers;

import com.alfgoto.rune.gameplay.danger.NaturalSwap;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.EntityTransformEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.event.world.EntitiesUnloadEvent;

/** Picks Bearers at spawn and follows them through death, unload and reload. */
final class BearerListener implements Listener {

    private final RuneBearers bearers;

    BearerListener(RuneBearers bearers) {
        this.bearers = bearers;
    }

    /** HIGH: after the Danger Level boost (NORMAL). */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent event) {
        // A table mob that replaces a natural spawn (D33) has the CUSTOM reason but is natural too.
        boolean natural = event.getSpawnReason() == SpawnReason.NATURAL
                || event.getSpawnReason() == SpawnReason.CUSTOM && NaturalSwap.active();
        if (natural && event.getEntity() instanceof Mob mob) {
            bearers.roll(mob);
        }
    }

    @EventHandler
    public void onLoad(EntitiesLoadEvent event) {
        event.getEntities().forEach(bearers::load);
    }

    @EventHandler
    public void onUnload(EntitiesUnloadEvent event) {
        event.getEntities().forEach(bearers::unload);
    }

    @EventHandler
    public void onDeath(EntityDeathEvent event) {
        bearers.forget(event.getEntity());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTransform(EntityTransformEvent event) {
        // A splitting slime is one mob becoming several: none of them inherits the Rune.
        if (event.getTransformReason() != EntityTransformEvent.TransformReason.SPLIT) {
            bearers.transform(event.getEntity(), event.getTransformedEntity());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTarget(EntityTargetLivingEntityEvent event) {
        if (event.getTarget() instanceof Player player) {
            bearers.targeted(event.getEntity(), player);
        }
    }
}
