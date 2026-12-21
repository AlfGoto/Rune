package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.combat.IgnoredMobs;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Allay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

/**
 * The shared laser shot (docs/jobs/combat-archery.md, Laser Rune): a beam from the player's eyes. It stops at the first
 * solid block or at the range, and goes through every mob on its line. It is straight, unless the weapon has Homing:
 * then it bends through the hostile mob closest to its line ({@link LaserPath}). The Laser Rune and the wands use it.
 *
 * <p>The beam is drawn by the preset of {@code effectId} (Visuals): the {@link EffectUsedEvent} has the beam's path,
 * its end as its center and its length as its radius.
 */
public final class LaserShot {

    /** What one beam did: where it stopped and the mobs it hurt. */
    public record Beam(Location end, List<Mob> hits) {}

    /** How far around the beam a mob can be and still be checked (a big mob's box). */
    private static final double SEARCH_MARGIN = 3;

    /** The beam is forgiving: every mob's box is this many blocks bigger on each side (a fatter beam). */
    static final double HIT_MARGIN = 0.4;

    private final ActiveEffects effects;
    private final HomingTargets homing;

    public LaserShot(ActiveEffects effects, HomingTargets homing) {
        this.effects = effects;
        this.homing = homing;
    }

    /**
     * Fires a beam of {@code range} blocks and hurts every mob on it for {@code damage} (already with the damage %).
     * The damage is an arrow's ({@code DamageType.ARROW}, caused by the player), so the melee % is not applied twice.
     */
    public Beam fire(Player player, String effectId, double range, double damage) {
        return fire(player, effectId, range, damage, 0, new ArrayList<>());
    }

    /**
     * Same as {@link #fire(Player, String, double, double)} but the beam is turned {@code yawOffsetDegrees} to the side
     * of where the player looks (Laser + Multishot: one nearly parallel beam per projectile). A turned beam resets the
     * mob's hit delay first, so the beams of one click all hurt the same mob.
     *
     * @param claimed the Homing targets of the other beams of the click (this beam adds its own): each beam takes a
     *     different mob when there are enough
     */
    public Beam fire(
            Player player,
            String effectId,
            double range,
            double damage,
            double yawOffsetDegrees,
            Collection<LivingEntity> claimed) {
        Location eye = player.getEyeLocation();
        eye.setYaw(eye.getYaw() + (float) yawOffsetDegrees);
        World world = eye.getWorld();
        Vector direction = eye.getDirection().normalize();
        Vector goal = null;
        if (Homing.active(effects.tool(player))) {
            LivingEntity target = homing.pick(eye, direction, range, claimed);
            if (target != null) {
                claimed.add(target);
                goal = target.getBoundingBox().getCenter();
            }
        }
        List<Vector> path = LaserPath.of(eye.toVector(), direction, goal, range);
        return beam(player, effectId, world, path, damage, entity -> true, yawOffsetDegrees != 0);
    }

    /**
     * A beam that does not come from the player's eyes (Arrow Rain: from the sky). It goes straight from {@code from}
     * (its direction) for {@code range} blocks, stops at the first solid block and hurts the mobs on its line that pass
     * {@code target}. It never bends (no Homing). The mob's hit delay is kept (like arrows).
     *
     * @return the mobs that were hit
     */
    public List<Mob> fireFrom(
            Player player, String effectId, Location from, double range, double damage, Predicate<Entity> target) {
        List<Vector> path = LaserPath.of(from.toVector(), from.getDirection(), null, range);
        return beam(player, effectId, from.getWorld(), path, damage, target, false).hits();
    }

    /** Cuts the line at its first block, hurts the mobs on it that pass {@code target}, and draws it. */
    private Beam beam(
            Player player,
            String effectId,
            World world,
            List<Vector> line,
            double damage,
            Predicate<Entity> target,
            boolean resetHitDelay) {
        List<Vector> path = LaserPath.stopAtBlock(line, (start, end) -> blockHit(world, start, end));

        BoundingBox area = BoundingBox.of(path.get(0), path.get(0));
        path.forEach(area::union);
        List<Mob> mobs = new ArrayList<>(world.getNearbyEntities(
                        area.expand(SEARCH_MARGIN), entity -> entity instanceof Mob
                                && !(entity instanceof Allay)
                                && !IgnoredMobs.isIgnored(entity)
                                && target.test(entity))
                .stream()
                .map(entity -> (Mob) entity)
                .toList());
        List<BoundingBox> boxes = mobs.stream().map(Mob::getBoundingBox).toList();
        List<Mob> hit = new ArrayList<>();
        for (int index : hitIndexes(path, boxes)) {
            hit.add(mobs.get(index));
        }
        List<Location> points = path.stream().map(point -> point.toLocation(world)).toList();
        EffectUsedEvent.fireAlong(player, effectId, points, LaserPath.length(path));
        DamageSource source = DamageSource.builder(DamageType.ARROW)
                .withCausingEntity(player)
                .withDirectEntity(player)
                .build();
        for (Mob mob : hit) {
            if (resetHitDelay) {
                mob.setNoDamageTicks(0);
            }
            mob.damage(damage, source);
        }
        return new Beam(points.get(points.size() - 1), hit);
    }

    /** Where the segment meets its first solid block, or {@code null}. */
    private static Vector blockHit(World world, Vector from, Vector to) {
        Vector segment = to.clone().subtract(from);
        double length = segment.length();
        if (length < 1e-9) {
            return null;
        }
        RayTraceResult block = world.rayTraceBlocks(
                from.toLocation(world), segment.normalize(), length, FluidCollisionMode.NEVER, true);
        return block == null ? null : block.getHitPosition();
    }

    /** The indexes of the boxes the beam's path crosses, each one once (pure: used by tests). */
    public static List<Integer> hitIndexes(List<Vector> path, List<BoundingBox> boxes) {
        Set<Integer> hit = new TreeSet<>();
        for (int i = 1; i < path.size(); i++) {
            Vector segment = path.get(i).clone().subtract(path.get(i - 1));
            double length = segment.length();
            if (length >= 1e-9) {
                hit.addAll(hitIndexes(path.get(i - 1), segment.normalize(), length, boxes));
            }
        }
        return List.copyOf(hit);
    }

    /** The indexes of the boxes one straight segment crosses within {@code length} blocks (pure: used by tests). */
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
