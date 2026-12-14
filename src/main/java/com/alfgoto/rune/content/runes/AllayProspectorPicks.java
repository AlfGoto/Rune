package com.alfgoto.rune.content.runes;

import java.util.Comparator;
import java.util.List;
import java.util.function.ToIntFunction;

/** Pure rules of the Allay Prospector: its range per Rank and which ores it outlines. No Bukkit. */
final class AllayProspectorPicks {

    private AllayProspectorPicks() {}

    /** Scan radius at {@code rank}: {@code base} at Rank 1, {@code step} more each Rank. */
    static int radius(int rank, double base, double step) {
        return (int) Math.round(base + step * (Math.max(1, rank) - 1));
    }

    /** The {@code max} candidates nearest to the player (by squared distance), nearest first. */
    static <T> List<T> nearest(List<T> candidates, int max, ToIntFunction<T> distanceSquared) {
        return candidates.stream()
                .sorted(Comparator.comparingInt(distanceSquared))
                .limit(Math.max(0, max))
                .toList();
    }
}
