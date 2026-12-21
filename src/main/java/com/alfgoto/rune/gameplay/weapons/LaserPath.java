package com.alfgoto.rune.gameplay.weapons;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BinaryOperator;
import org.bukkit.util.Vector;

/**
 * The line a laser beam follows, as points joined by straight segments (pure maths, no world access). Without a target
 * it is one straight segment. With Homing it curves from the eyes to the target, goes through it, then goes on straight
 * in the direction it has there. The length is always the laser's range.
 */
public final class LaserPath {

    /** The curve is cut in segments of about this many blocks. */
    private static final double SEGMENT = 1;

    private static final int MIN_SEGMENTS = 8;

    private LaserPath() {}

    /**
     * @param start the eyes
     * @param direction where the player looks (any length)
     * @param target the mob's body centre to bend through, or {@code null} for a straight beam
     * @param range the length of the beam in blocks
     */
    public static List<Vector> of(Vector start, Vector direction, Vector target, double range) {
        Vector aim = direction.clone().normalize();
        List<Vector> path = new ArrayList<>();
        path.add(start.clone());
        if (target == null) {
            path.add(start.clone().add(aim.multiply(range)));
            return path;
        }
        double distance = start.distance(target);
        // A quadratic Bézier curve: it leaves along the aim and arrives at the target.
        Vector control = start.clone().add(aim.multiply(distance / 2));
        int segments = (int) Math.max(MIN_SEGMENTS, Math.ceil(distance / SEGMENT));
        double left = range;
        Vector last = start;
        for (int i = 1; i <= segments; i++) {
            double t = (double) i / segments;
            Vector next = start.clone()
                    .multiply((1 - t) * (1 - t))
                    .add(control.clone().multiply(2 * (1 - t) * t))
                    .add(target.clone().multiply(t * t));
            double step = next.distance(last);
            if (step >= left) {
                path.add(last.clone().add(next.clone().subtract(last).normalize().multiply(left)));
                return path;
            }
            path.add(next);
            left -= step;
            last = next;
        }
        Vector onward = target.clone().subtract(control).normalize();
        path.add(target.clone().add(onward.multiply(left)));
        return path;
    }

    /**
     * The path up to the first block on it.
     *
     * @param blockHit where the segment from the first point to the second meets a block, or {@code null}
     */
    public static List<Vector> stopAtBlock(List<Vector> path, BinaryOperator<Vector> blockHit) {
        List<Vector> open = new ArrayList<>();
        open.add(path.get(0));
        for (int i = 1; i < path.size(); i++) {
            Vector hit = blockHit.apply(path.get(i - 1), path.get(i));
            if (hit != null) {
                open.add(hit);
                break;
            }
            open.add(path.get(i));
        }
        return open;
    }

    /** The length of the path in blocks. */
    public static double length(List<Vector> path) {
        double length = 0;
        for (int i = 1; i < path.size(); i++) {
            length += path.get(i).distance(path.get(i - 1));
        }
        return length;
    }
}
