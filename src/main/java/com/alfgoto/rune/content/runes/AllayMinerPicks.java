package com.alfgoto.rune.content.runes;

import java.util.Comparator;
import java.util.List;
import java.util.function.ToIntFunction;

/** Which ores the Allay Miner takes this beat. Pure rule, no Bukkit. */
final class AllayMinerPicks {

    private AllayMinerPicks() {}

    /** The {@code count} candidates nearest to the player (by squared distance), nearest first. */
    static <T> List<T> nearest(List<T> candidates, ToIntFunction<T> distanceSquared, int count) {
        return candidates.stream()
                .sorted(Comparator.comparingInt(distanceSquared))
                .limit(Math.max(0, count))
                .toList();
    }
}
