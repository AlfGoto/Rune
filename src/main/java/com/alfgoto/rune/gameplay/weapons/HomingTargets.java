package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.zap.ZapTargets;
import java.util.Collection;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.Vector;

/**
 * The Homing target pick in the world, shared by the homing arrows ({@link HomingListener}) and the bent lasers
 * ({@link LaserShot}): the hostile mob closest to a flight line ({@link Homing#pick}), in line of sight. Numbers:
 * config {@code runes.homing} (cone-degrees, range).
 */
public final class HomingTargets {

    private final double coneDegrees;
    private final double range;

    public HomingTargets(double coneDegrees, double range) {
        this.coneDegrees = coneDegrees;
        this.range = range;
    }

    /**
     * @param from where the projectile is
     * @param direction where it goes (any length)
     * @param maxRange how far the projectile itself can reach (the Homing range still caps it)
     * @param claimed mobs already picked by another projectile of the same shot
     * @return the mob to bend towards, or {@code null} for "fly straight"
     */
    public LivingEntity pick(Location from, Vector direction, double maxRange, Collection<LivingEntity> claimed) {
        double reach = Math.min(range, maxRange);
        return Homing.pick(
                from.toVector(),
                direction,
                ZapTargets.hostilesNear(from, reach, Integer.MAX_VALUE),
                mob -> mob.getBoundingBox().getCenter(),
                coneDegrees,
                reach,
                mob -> lineOfSight(from, mob),
                claimed);
    }

    private static boolean lineOfSight(Location from, LivingEntity mob) {
        Vector to = mob.getBoundingBox().getCenter().subtract(from.toVector());
        double distance = to.length();
        if (distance < 1e-6) {
            return true;
        }
        return from.getWorld()
                        .rayTraceBlocks(from, to.normalize(), distance, FluidCollisionMode.NEVER, true)
                == null;
    }
}
