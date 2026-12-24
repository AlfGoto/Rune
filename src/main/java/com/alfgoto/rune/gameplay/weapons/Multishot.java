package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.effects.Stacking;
import java.util.List;
import org.bukkit.util.Vector;

/**
 * Multishot maths (docs/jobs/combat-archery.md, "Multishot"): Rank N = N extra projectiles, fanned out around the base
 * shot, flat ({@link #yawOffset}) or in a small round cone ({@link #cone}). Pure; the arrows are spawned by
 * {@link MultishotListener}.
 */
public final class Multishot {

    /** Effect id of the Multishot Rune. */
    public static final String EFFECT = "multishot";

    /** Where each extra shot of a cone ring sits around the aim, in degrees: right, left, up, down, the diagonals. */
    private static final int[] CONE_ANGLES = {0, 180, 90, 270, 45, 225, 135, 315};

    private Multishot() {}

    /** How many extra projectiles the Runes in {@code sources} add (0 when there is no Multishot). */
    public static int extra(List<Stacking.Source> sources) {
        return Math.max(0, (int) Math.round(Stacking.total(EFFECT, sources)));
    }

    /**
     * Yaw offset (degrees) of extra shot {@code index} (0-based): the extra shots alternate right and left of the
     * base shot, each pair {@code stepDegrees} wider, so the base shot stays in the middle.
     */
    public static double yawOffset(int index, double stepDegrees) {
        int ring = index / 2 + 1;
        return (index % 2 == 0 ? 1 : -1) * ring * stepDegrees;
    }

    /**
     * The direction of extra shot {@code index} (0-based) in a round cone around {@code aim}: rings of 8 shots (right,
     * left, up, down, then the diagonals), each ring {@code stepDegrees} wider, never more than {@code maxDegrees} from
     * the aim. It turns around the aim itself, so it stays round when looking up or down. Same length as {@code aim}.
     */
    public static Vector cone(Vector aim, int index, double stepDegrees, double maxDegrees) {
        double around = Math.toRadians(CONE_ANGLES[index % CONE_ANGLES.length]);
        double off = Math.toRadians(Math.min(maxDegrees, (index / CONE_ANGLES.length + 1) * stepDegrees));
        Vector forward = aim.clone().normalize();
        Vector right = forward.getCrossProduct(new Vector(0, 1, 0));
        // Looking straight up or down: any level direction is "right".
        right = right.lengthSquared() < 1e-9 ? new Vector(1, 0, 0) : right.normalize();
        Vector up = right.getCrossProduct(forward);
        Vector side = right.multiply(Math.cos(around)).add(up.multiply(Math.sin(around)));
        return forward.multiply(Math.cos(off)).add(side.multiply(Math.sin(off))).multiply(aim.length());
    }
}
