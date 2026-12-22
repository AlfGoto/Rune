package com.alfgoto.rune.content.runes;

import java.util.function.IntPredicate;

/**
 * The numbers of Ground Slam, with no Bukkit. The stacked effect value is the damage per block fallen; the Rank
 * (for the radius) is read back from it.
 */
record GroundSlamRules(
        double base, double perRank, double minHeight, double radius, double radiusPerRank, double maxRadius) {

    /** So a fall of exactly N blocks counts as N, whatever the rounding of the positions. */
    private static final double EPSILON = 1e-3;

    /** The reach of the impact for this damage per block, never above the max radius. */
    double radius(double damagePerBlock) {
        return radius(damagePerBlock, base, perRank, radius, radiusPerRank, maxRadius);
    }

    /** The reach of an impact Rune (also Dive Bomb): the Rank is read back from the stacked value. */
    static double radius(
            double value, double base, double perRank, double radius, double radiusPerRank, double maxRadius) {
        double ranksAboveOne = perRank > 0 ? Math.max(0, Math.round((value - base) / perRank)) : 0;
        return Math.min(maxRadius, radius + radiusPerRank * ranksAboveOne);
    }

    /** Damage of an impact: per full block fallen, with no maximum height. */
    static double damage(double damagePerBlock, double startY, double landY) {
        return damagePerBlock * Math.floor(Math.max(0, startY - landY) + EPSILON);
    }

    /**
     * Whether there is no ground within {@code minHeight} blocks under {@code feetY}.
     *
     * @param groundAt whether the block at this Y (under the player) is ground; its top is Y + 1
     */
    boolean highEnough(double feetY, IntPredicate groundAt) {
        for (int y = (int) Math.floor(feetY); y + 1 > feetY - minHeight + EPSILON; y--) {
            if (groundAt.test(y)) {
                return false;
            }
        }
        return true;
    }
}
