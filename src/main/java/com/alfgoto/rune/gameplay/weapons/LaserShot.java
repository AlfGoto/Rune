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

    /** Whether a beam may hit {@code entity}: any mob, passive ones included. Never a player, Allay or ignored mob. */
    public static boolean isTarget(Entity entity) {
        return entity instanceof Mob && !(entity instanceof Allay) && !IgnoredMobs.isIgnored(entity);
    }

    /**
     * Fires a beam of {@code range} blocks and hurts every mob on it for {@code damage} (already with the damage %).
     * The damage is an arrow's ({@code DamageType.ARROW}, caused by the player), so the melee % is not applied twice.
     */
    public Beam fire(Player player, String effectId, double range, double damage) {
        return fire(player, null, effectId, range, damage, false, new ArrayList<>(), mob -> true);
    }

    /**
     * The beams of one shot as a cone: the base beam where the player looks, then {@code extra} more in a small round
     * cone of {@code degrees} around it ({@link Multishot#cone}). Each one does the full {@code damage}. With Homing,
     * each one bends to its own mob. The base beam is first in the list.
     */
    public List<Beam> fireCone(
            Player player,
            String effectId,
            double range,
            double damage,
            int extra,
            double degrees) {
        List<LivingEntity> claimed = new ArrayList<>();
        List<Beam> beams = new ArrayList<>();
        Location eye = player.getEyeLocation();
        beams.add(trace(player, eye, true, false, effectId, range, damage, claimed, mob -> true));
        for (Vector direction : Multishot.cone(eye.getDirection(), extra, degrees, Multishot.randomTurn())) {
            Location turned = player.getEyeLocation().setDirection(direction);
            beams.add(trace(player, turned, true, true, effectId, range, damage, claimed, mob -> true));
        }
        return beams;
    }

    /**
     * {@code count} beams, all in a random cone of {@code halfDegrees} around where the player looks (Shotgun): none
     * keeps the aim, and each one resets the mob's hit delay, so beams on the same mob all count.
     */
    public List<Beam> fireScattered(
            Player player, String effectId, double range, double damage, int count, double halfDegrees) {
        List<LivingEntity> claimed = new ArrayList<>();
        List<Beam> beams = new ArrayList<>();
        Location eye = player.getEyeLocation();
        for (Vector direction : Multishot.randomCone(
                eye.getDirection(),
                count,
                halfDegrees,
                java.util.concurrent.ThreadLocalRandom.current()::nextDouble)) {
            Location turned = player.getEyeLocation().setDirection(direction);
            beams.add(trace(player, turned, true, true, effectId, range, damage, claimed, mob -> true));
        }
        return beams;
    }

    /**
     * A beam from {@code from} (its direction is the aim; null = the player's eyes), still shot by the player, hurting
     * only the mobs {@code canHit} accepts (a weapon copy: the Allay Marksman). A beam with its own start is already
     * aimed: the Homing of the held weapon never bends it.
     *
     * @param turned an extra beam of Multishot: it resets the mob's hit delay first, so all beams hurt the same mob
     * @param claimed the Homing targets of the other beams of the shot (this beam adds its own): each beam takes a
     *     different mob when there are enough
     */
    public Beam fire(
            Player player,
            Location from,
            String effectId,
            double range,
            double damage,
            boolean turned,
            Collection<LivingEntity> claimed,
            Predicate<? super Mob> canHit) {
        Location eye = from == null ? player.getEyeLocation() : from.clone();
        return trace(player, eye, from == null, turned, effectId, range, damage, claimed, canHit);
    }

    /**
     * One beam from {@code eye}. {@code held}: shot with the held weapon, so its Homing bends it. {@code turned}: not
     * the beam of the aim (Multishot), so the mob's hit delay is reset first.
     */
    private Beam trace(
            Player player,
            Location eye,
            boolean held,
            boolean turned,
            String effectId,
            double range,
            double damage,
            Collection<LivingEntity> claimed,
            Predicate<? super Mob> canHit) {
        World world = eye.getWorld();
        Vector direction = eye.getDirection().normalize();
        Vector goal = null;
        if (held && Homing.active(effects.tool(player))) {
            LivingEntity target = homing.pick(eye, direction, range, claimed);
            if (target != null) {
                claimed.add(target);
                goal = target.getBoundingBox().getCenter();
            }
        }
        List<Vector> path = LaserPath.stopAtBlock(
                LaserPath.of(eye.toVector(), direction, goal, range), (start, end) -> blockHit(world, start, end));

        BoundingBox area = BoundingBox.of(path.get(0), path.get(0));
        path.forEach(area::union);
        List<Mob> mobs = new ArrayList<>(world.getNearbyEntities(area.expand(SEARCH_MARGIN), LaserShot::isTarget)
                .stream()
                .map(entity -> (Mob) entity)
                .filter(canHit)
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
            if (turned) {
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
