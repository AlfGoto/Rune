package com.alfgoto.rune.gameplay.woodcutting;

/** The effect ids of the Woodcutting Relic Traits (docs/jobs/woodcutting.md, Relics) and their pure rules. */
public final class RelicTraits {

    /** Timberfall: fells the whole tree, no block cap. The binding value is the safety cap on blocks. */
    public static final String TIMBERFALL = "timberfall";

    /** Evoker's Hatchet: a click in air sends a line of evoker fangs that fells trees. The value is 1 (on). */
    public static final String FANG_LINE = "fang_line";

    /** Creaking Axe: hostile mobs the player looks at freeze while it is held. The value is 1 (on). */
    public static final String FREEZE_GAZERS = "freeze_gazers";

    /** Motherroot: every Felled Tree regrows at once, as if bone-mealed (x0.25 XP). The value is 1 (on). */
    public static final String REGROW = "regrow";

    /** Worldfeller: a click in air sends a wave of evoker fangs that fells every tree in a cone. The value is 1 (on). */
    public static final String FANG_WAVE = "fang_wave";

    /** Grovewarden: Regeneration II and Resistance I in forest Places while held. The value is 1 (on). */
    public static final String FOREST_GUARD = "forest_guard";

    private RelicTraits() {}

    /**
     * Whether a block at the horizontal offset ({@code dx}, {@code dz}) from the player is in the cone that opens
     * in the horizontal direction ({@code lookX}, {@code lookZ}).
     *
     * @param range the cone length in blocks (blocks further away are out)
     * @param halfAngleDegrees the angle between the look and the cone's edge
     */
    public static boolean inCone(
            double lookX, double lookZ, double dx, double dz, double range, double halfAngleDegrees) {
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (distance > range) {
            return false;
        }
        if (distance < 1.0E-6) {
            return true;
        }
        double lookLength = Math.sqrt(lookX * lookX + lookZ * lookZ);
        if (lookLength < 1.0E-6) {
            return false;
        }
        double cos = (lookX * dx + lookZ * dz) / (lookLength * distance);
        return cos >= Math.cos(Math.toRadians(halfAngleDegrees));
    }

    /**
     * Whether a mob at {@code toMob} (a vector from the player's eyes) is in the player's view cone.
     *
     * @param look the player's look direction (unit vector)
     * @param minDot the smallest dot product of the look and the direction to the mob, 1 = dead centre
     */
    public static boolean looksAt(double[] look, double[] toMob, double minDot) {
        double length = Math.sqrt(toMob[0] * toMob[0] + toMob[1] * toMob[1] + toMob[2] * toMob[2]);
        if (length == 0) {
            return true;
        }
        double dot = (look[0] * toMob[0] + look[1] * toMob[1] + look[2] * toMob[2]) / length;
        return dot >= minDot;
    }
}
