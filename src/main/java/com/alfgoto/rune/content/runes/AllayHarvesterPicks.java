package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.blocktracking.FarmingCrops;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.ToIntFunction;
import org.bukkit.Material;

/** Which crop the Allay Harvester takes this trip, and how often. Pure rules. */
final class AllayHarvesterPicks {

    private AllayHarvesterPicks() {}

    /** The candidate nearest to the player (by squared distance), if any. */
    static <T> Optional<T> nearest(List<T> candidates, ToIntFunction<T> distanceSquared) {
        return candidates.stream().min(Comparator.comparingInt(distanceSquared));
    }

    /** Seconds between two trips at {@code rank}: {@code base} at Rank 1, {@code step} less each Rank, never below {@code min}. */
    static double intervalSeconds(int rank, double base, double step, double min) {
        return Math.max(min, base - step * (Math.max(1, rank) - 1));
    }

    /**
     * True for a crop the Allay may harvest: an age crop at its last stage. Berry bushes are harvested by
     * right-click, so they are never taken. Young crops never are.
     */
    static boolean harvestable(Material type, int age, int maxAge) {
        return FarmingCrops.AGE_CROPS.contains(type) && type != Material.SWEET_BERRY_BUSH && age >= maxAge;
    }
}
