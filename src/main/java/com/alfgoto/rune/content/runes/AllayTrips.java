package com.alfgoto.rune.content.runes;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.ToIntFunction;
import org.bukkit.block.Block;

/** Shared rules of the one-target-per-trip Allay Runes (Miner, Harvester): which target, and how often. */
final class AllayTrips {

    private AllayTrips() {}

    /** The candidate nearest to the player (by squared distance), if any. */
    static <T> Optional<T> nearest(List<T> candidates, ToIntFunction<T> distanceSquared) {
        return candidates.stream().min(Comparator.comparingInt(distanceSquared));
    }

    /** Seconds between two trips at {@code rank}: {@code base} at Rank 1, {@code step} less each Rank, never below {@code min}. */
    static double intervalSeconds(int rank, double base, double step, double min) {
        return Math.max(min, base - step * (Math.max(1, rank) - 1));
    }

    /** Squared distance between two blocks. */
    static int distanceSquared(Block a, Block b) {
        int x = a.getX() - b.getX();
        int y = a.getY() - b.getY();
        int z = a.getZ() - b.getZ();
        return x * x + y * y + z * z;
    }
}
