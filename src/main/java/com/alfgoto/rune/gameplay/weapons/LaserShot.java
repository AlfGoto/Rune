package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.combat.IgnoredMobs;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Allay;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

/**
 * The shared laser shot (docs/jobs/combat-archery.md, Laser Rune): a straight beam from the player's eyes. It stops at
 * the first solid block or at the range, and goes through every mob on its line. The Laser Rune uses it; wands will too.
 *
 * <p>The beam is drawn by the preset of {@code effectId} (Visuals): the {@link EffectUsedEvent} has the beam's end as
 * its center, the beam length as its radius, and the player's eyes are the start.
 */
public final class LaserShot {

    /** How far around the beam a mob can be and still be checked (a big mob's box). */
    private static final double SEARCH_MARGIN = 3;

    /** The beam is forgiving: every mob's box is this many blocks bigger on each side (a fatter beam). */
    static final double HIT_MARGIN = 0.4;

    /**
     * Fires a beam of {@code range} blocks and hurts every mob on it for {@code damage} (already with the damage %).
     * The damage is an arrow's ({@code DamageType.ARROW}, caused by the player), so the melee % is not applied twice.
     *
     * @return the mobs that were hit
     */
    public List<Mob> fire(Player player, String effectId, double range, double damage) {
        return fire(player, effectId, range, damage, 0);
    }

    /**
     * Same as {@link #fire(Player, String, double, double)} but the beam is turned {@code yawOffsetDegrees} to the side
     * of where the player looks (Laser + Multishot: one nearly parallel beam per projectile). A turned beam resets the
     * mob's hit delay first, so the beams of one click all hurt the same mob.
     */
    public List<Mob> fire(Player player, String effectId, double range, double damage, double yawOffsetDegrees) {
        return fire(player, null, effectId, range, damage, yawOffsetDegrees, mob -> true);
    }

    /**
     * The same beam from {@code from} (its direction is the aim; null = the player's eyes), still shot by the player,
     * hurting only the mobs {@code canHit} accepts (a weapon copy: the Allay Marksman).
     */
    public List<Mob> fire(
            Player player,
            Location from,
            String effectId,
            double range,
            double damage,
            double yawOffsetDegrees,
            Predicate<? super Mob> canHit) {
        Location eye = from == null ? player.getEyeLocation() : from.clone();
        eye.setYaw(eye.getYaw() + (float) yawOffsetDegrees);
        World world = eye.getWorld();
        Vector start = eye.toVector();
        Vector direction = eye.getDirection().normalize();
        Vector end = end(eye, range).toVector();
        double length = end.distance(start);

        List<Mob> mobs = new ArrayList<>(world.getNearbyEntities(
                        BoundingBox.of(start, end).expand(SEARCH_MARGIN), entity -> entity instanceof Mob
                                && !(entity instanceof Allay)
                                && !IgnoredMobs.isIgnored(entity))
                .stream()
                .map(entity -> (Mob) entity)
                .filter(canHit)
                .toList());
        List<BoundingBox> boxes = mobs.stream().map(Mob::getBoundingBox).toList();
        List<Mob> hit = new ArrayList<>();
        for (int index : hitIndexes(start, direction, length, boxes)) {
            hit.add(mobs.get(index));
        }
        Bukkit.getPluginManager()
                .callEvent(new EffectUsedEvent(player, effectId, end.toLocation(world), List.of(), length, from));
        DamageSource source = DamageSource.builder(DamageType.ARROW)
                .withCausingEntity(player)
                .withDirectEntity(player)
                .build();
        for (Mob mob : hit) {
            if (yawOffsetDegrees != 0) {
                mob.setNoDamageTicks(0);
            }
            mob.damage(damage, source);
        }
        return hit;
    }

    /** Where a beam from {@code eye} stops: the first solid block it meets, else the end of the range. */
    public Location end(Location eye, double range) {
        World world = eye.getWorld();
        Vector start = eye.toVector();
        Vector direction = eye.getDirection().normalize();
        RayTraceResult block = world.rayTraceBlocks(eye, direction, range, FluidCollisionMode.NEVER, true);
        double length = block == null ? range : Math.min(range, block.getHitPosition().distance(start));
        return start.add(direction.multiply(length)).toLocation(world);
    }

    /** The indexes of the boxes the beam crosses within {@code length} blocks (pure: used by tests). */
    public static List<Integer> hitIndexes(Vector start, Vector direction, double length, List<BoundingBox> boxes) {
        List<Integer> hit = new ArrayList<>();
        for (int i = 0; i < boxes.size(); i++) {
            // A beam that starts inside a box also hits it (rayTrace returns the start then).
            if (boxes.get(i).clone().expand(HIT_MARGIN).rayTrace(start, direction, length) != null) {
                hit.add(i);
            }
        }
        return hit;
    }

    /**
     * The cooldown of a shot: {@code baseSeconds} shortened by Attack Speed ({@code percent} multiplies the shots per
     * second, so a +100% makes the cooldown half).
     */
    public static double cooldownSeconds(double baseSeconds, double attackSpeedPercent) {
        return baseSeconds / Math.max(0.01, AttackSpeed.multiplier(attackSpeedPercent));
    }
}
