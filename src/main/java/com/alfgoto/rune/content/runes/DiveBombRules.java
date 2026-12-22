package com.alfgoto.rune.content.runes;

/**
 * The numbers of Dive Bomb, with no Bukkit. The stacked effect value is the damage of the explosion; the Rank (for
 * the radius) is read back from it.
 *
 * @param minSpeed the speed, in blocks per tick, from which a landing explodes
 */
record DiveBombRules(
        double base, double perRank, double minSpeed, double radius, double radiusPerRank, double maxRadius) {

    /** The reach of the explosion for this damage, never above the max radius. */
    double radius(double damage) {
        return GroundSlamRules.radius(damage, base, perRank, radius, radiusPerRank, maxRadius);
    }

    boolean fastEnough(double speed) {
        return speed >= minSpeed;
    }
}
