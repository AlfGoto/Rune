package com.alfgoto.rune.gameplay.weapons;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Firework;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.FireworkExplodeEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * The rockets of one Multishot shot: every one of them counts on a living entity. Vanilla gives it a short no-damage
 * time after a hit, so rockets exploding together would hurt it once. Just before a rocket explodes, that time is
 * cleared on the living entities whose last hit came from another rocket of the same shot
 * (docs/jobs/combat-archery/fireworks-multishot-homing.md). Never on the shooter.
 */
public final class RocketVolley implements Listener {

    /** A bit more than the 5 blocks a firework explosion reaches. */
    private static final double BLAST_REACH = 6;

    private final NamespacedKey key;

    public RocketVolley(Plugin plugin) {
        this.key = new NamespacedKey(plugin, "shot_volley");
    }

    /** Makes {@code base} the first rocket of a volley. Call it before copying it: the copies keep the mark. */
    void start(Firework base) {
        base.getPersistentDataContainer().set(key, PersistentDataType.STRING, base.getUniqueId().toString());
    }

    /** Puts {@code rocket} in the volley {@code first} started (a rocket spawned on its own, not copied). */
    void join(Firework rocket, Firework first) {
        String volley = volleyOf(first);
        if (volley != null) {
            rocket.getPersistentDataContainer().set(key, PersistentDataType.STRING, volley);
        }
    }

    private String volleyOf(Entity rocket) {
        return rocket.getPersistentDataContainer().get(key, PersistentDataType.STRING);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onExplode(FireworkExplodeEvent event) {
        Firework rocket = event.getEntity();
        String volley = volleyOf(rocket);
        if (volley == null) {
            return;
        }
        for (Entity near : rocket.getNearbyEntities(BLAST_REACH, BLAST_REACH, BLAST_REACH)) {
            if (near instanceof LivingEntity mob
                    && !mob.equals(rocket.getShooter())
                    && mob.getLastDamageCause() instanceof EntityDamageByEntityEvent hit
                    && hit.getDamager() instanceof Firework other
                    && !other.equals(rocket)
                    && volley.equals(volleyOf(other))) {
                mob.setNoDamageTicks(0);
            }
        }
    }
}
