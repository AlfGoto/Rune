package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.effects.Stacking;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import org.bukkit.util.Vector;

/**
 * Homing maths (docs/jobs/combat-archery.md, "Homing"): which mob an arrow bends towards, and how it turns. Pure, no
 * world access: the line of sight is a predicate given by the caller. The flying arrows are steered by
 * {@link HomingListener}.
 */
public final class Homing {

    /** Effect id of the Homing Rune. */
    public static final String EFFECT = "homing";

    private Homing() {}

    /** Whether the Runes in {@code sources} include Homing. */
    public static boolean active(List<Stacking.Source> sources) {
        return Stacking.total(EFFECT, sources) > 0;
    }

    /**
     * The mob closest to the arrow's own flight line.
     *
     * @param from the arrow's position
     * @param direction the arrow's flight direction (any length)
     * @param candidates hostile mobs (the caller filters them)
     * @param position where a candidate is (its body centre)
     * @param coneDegrees full opening angle of the cone ahead
     * @param range maximum distance in blocks
     * @param visible line of sight from the arrow to the candidate
     * @param claimed mobs already picked by another arrow of the same shot: used only when no other mob is left
     * @return the chosen mob, or {@code null} for "fly straight"
     */
    public static <T> T pick(
            Vector from,
            Vector direction,
            Collection<T> candidates,
            Function<T, Vector> position,
            double coneDegrees,
            double range,
            Predicate<T> visible,
            Collection<T> claimed) {
        if (direction.lengthSquared() < 1e-12) {
            return null;
        }
        Vector dir = direction.clone().normalize();
        double minCos = Math.cos(Math.toRadians(coneDegrees / 2));
        List<T> fresh = new ArrayList<>();
        List<T> shared = new ArrayList<>();
        for (T candidate : candidates) {
            Vector to = position.apply(candidate).clone().subtract(from);
            double distance = to.length();
            if (distance > range || distance < 1e-6 || to.dot(dir) / distance < minCos || !visible.test(candidate)) {
                continue;
            }
            (claimed.contains(candidate) ? shared : fresh).add(candidate);
        }
        List<T> pool = fresh.isEmpty() ? shared : fresh;
        T best = null;
        double bestOffset = Double.MAX_VALUE;
        for (T candidate : pool) {
            double offset = lineDistance(from, dir, position.apply(candidate));
            if (offset < bestOffset) {
                bestOffset = offset;
                best = candidate;
            }
        }
        return best;
    }

    /** Distance from {@code point} to the half line starting at {@code from} along the unit vector {@code dir}. */
    static double lineDistance(Vector from, Vector dir, Vector point) {
        Vector to = point.clone().subtract(from);
        return to.clone().subtract(dir.clone().multiply(to.dot(dir))).length();
    }

    /**
     * The new velocity: same speed, direction turned towards {@code target} by at most {@code maxTurnDegrees}
     * (so it curves; no instant turn).
     */
    public static Vector steer(Vector velocity, Vector from, Vector target, double maxTurnDegrees) {
        double speed = velocity.length();
        Vector to = target.clone().subtract(from);
        if (speed < 1e-9 || to.lengthSquared() < 1e-12) {
            return velocity.clone();
        }
        Vector current = velocity.clone().normalize();
        Vector wanted = to.normalize();
        double angle = Math.acos(Math.max(-1, Math.min(1, current.dot(wanted))));
        double max = Math.toRadians(maxTurnDegrees);
        if (angle <= max) {
            return wanted.multiply(speed);
        }
        Vector axis = current.clone().crossProduct(wanted);
        if (axis.lengthSquared() < 1e-12) {
            return velocity.clone();
        }
        return current.rotateAroundAxis(axis.normalize(), max).multiply(speed);
    }
}
