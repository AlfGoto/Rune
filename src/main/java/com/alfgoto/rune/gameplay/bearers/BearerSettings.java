package com.alfgoto.rune.gameplay.bearers;

import com.alfgoto.rune.gameplay.danger.DangerLevel;
import java.util.Map;
import java.util.Set;

/**
 * The numbers of Rune Bearers (config {@code rune-bearers.*}) and the pure rules that use them.
 *
 * @param minLevel the Danger Level from which a mob can be a Bearer, per dimension
 * @param chance chance at the minimum (0.01 = 1%)
 * @param chancePerLevel extra chance per Danger Level above the minimum
 * @param maxChance the chance never goes above this
 * @param rankStep Danger Levels above the minimum for one more Rank
 * @param maxRank the highest Rank a Bearer gets
 * @param spacing at most one Bearer within this many blocks
 * @param health health multiplier, on top of the Danger Level boost
 * @param scale size multiplier of an adult
 * @param never mob type ids (lower case) that are never Bearers
 */
public record BearerSettings(
        Map<DangerLevel.Dimension, Double> minLevel,
        double chance,
        double chancePerLevel,
        double maxChance,
        double rankStep,
        int maxRank,
        double spacing,
        double health,
        double scale,
        Set<String> never) {

    /** The chance that a natural hostile spawn is a Bearer: 0 below the minimum Danger Level. */
    public double chance(DangerLevel.Dimension dimension, double level) {
        double above = level - minLevel.get(dimension);
        return above < 0 ? 0 : Math.min(maxChance, chance + above * chancePerLevel);
    }

    /** The Rank follows the danger: 1 at the minimum, one more every {@link #rankStep} levels. */
    public int rank(DangerLevel.Dimension dimension, double level) {
        double above = Math.max(0, level - minLevel.get(dimension));
        return (int) Math.min(maxRank, 1 + Math.floor(above / rankStep));
    }
}
