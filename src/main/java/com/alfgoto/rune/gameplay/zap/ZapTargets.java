package com.alfgoto.rune.gameplay.zap;

import com.alfgoto.rune.gameplay.combat.IgnoredMobs;
import java.util.Comparator;
import java.util.List;
import java.util.function.ToDoubleFunction;
import org.bukkit.Location;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;

/**
 * The Zap target picker: which hostile mobs a zap hits. Shared by the Allay Guardian and the Zap Armor Rune.
 * Never players, never passive mobs (only {@link Enemy}).
 */
public final class ZapTargets {

    private ZapTargets() {}

    /** Whether a zap may hit {@code entity}: a living, hostile mob. */
    public static boolean isTarget(Entity entity) {
        return entity instanceof LivingEntity living
                && living instanceof Enemy
                && !living.isDead()
                && !IgnoredMobs.isIgnored(living);
    }

    /** The {@code count} hostile mobs nearest to {@code from} within {@code radius} blocks, nearest first. */
    public static List<LivingEntity> hostilesNear(Location from, double radius, int count) {
        List<LivingEntity> found = from.getWorld()
                .getNearbyEntities(from, radius, radius, radius, ZapTargets::isTarget)
                .stream()
                .map(LivingEntity.class::cast)
                .toList();
        return nearest(within(found, entity -> entity.getLocation().distanceSquared(from), radius), entity -> entity.getLocation().distanceSquared(from), count);
    }

    /** Keeps candidates inside a sphere of {@code radius} (the entity scan is a box, its corners reach further). */
    public static <T> List<T> within(List<T> candidates, ToDoubleFunction<T> distanceSquared, double radius) {
        return candidates.stream()
                .filter(c -> distanceSquared.applyAsDouble(c) <= radius * radius)
                .toList();
    }

    /** The {@code count} candidates with the smallest distance, nearest first. Pure rule, no Bukkit. */
    public static <T> List<T> nearest(List<T> candidates, ToDoubleFunction<T> distanceSquared, int count) {
        return candidates.stream()
                .sorted(Comparator.comparingDouble(distanceSquared))
                .limit(Math.max(0, count))
                .toList();
    }
}
