package com.alfgoto.rune.gameplay.danger;

import java.util.ArrayList;
import java.util.List;

/** Pure maths of the mob types (D33): which type replaces a vanilla hostile spawn at a Danger Level. */
public final class MobTypes {

    /** One row of the table: a mob type, the dimension it appears in, its minimum Danger Level and its weight. */
    public record Entry(String type, DangerLevel.Dimension dimension, double minLevel, double weight) {}

    /** Numbers from config {@code danger.mob-types.*}. */
    public record Settings(double swapChance, List<Entry> entries) {}

    private MobTypes() {}

    /** Entries unlocked in this dimension at this Danger Level. */
    public static List<Entry> unlocked(Settings settings, DangerLevel.Dimension dimension, double dangerLevel) {
        List<Entry> result = new ArrayList<>();
        for (Entry entry : settings.entries()) {
            if (entry.dimension() == dimension && dangerLevel >= entry.minLevel() && entry.weight() > 0) {
                result.add(entry);
            }
        }
        return result;
    }

    /**
     * The replacement type, or {@code null} to keep the vanilla mob.
     *
     * @param swapRoll uniform random in [0, 1): below the swap chance means a swap
     * @param pickRoll uniform random in [0, 1): picks among the unlocked entries by weight
     */
    public static String pick(
            Settings settings, DangerLevel.Dimension dimension, double dangerLevel, double swapRoll, double pickRoll) {
        List<Entry> pool = unlocked(settings, dimension, dangerLevel);
        if (pool.isEmpty() || swapRoll >= settings.swapChance()) {
            return null;
        }
        double total = 0;
        for (Entry entry : pool) {
            total += entry.weight();
        }
        double target = pickRoll * total;
        for (Entry entry : pool) {
            target -= entry.weight();
            if (target < 0) {
                return entry.type();
            }
        }
        return pool.get(pool.size() - 1).type();
    }
}
