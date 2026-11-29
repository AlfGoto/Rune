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

    private RelicTraits() {}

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
