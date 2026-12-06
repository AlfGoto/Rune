package com.alfgoto.rune.gameplay.customblocks;

import com.alfgoto.rune.gameplay.jobs.Job;
import java.util.Objects;
import org.bukkit.Material;

/**
 * How a Custom crop is planted, grows and drops (ADR 0006).
 *
 * @param id the Custom Block id
 * @param seed the vanilla item planted on farmland; a ripe crop drops it too
 * @param job the Job whose level is needed to plant it
 * @param minLevel the Job Level needed to plant it
 * @param slowdown grows this many times slower than its vanilla crop (1 = same speed)
 * @param minDrops seeds dropped by a ripe crop, at least
 * @param maxDrops seeds dropped by a ripe crop, at most (a young crop gives its seed back)
 */
public record CropRules(
        String id, Material seed, Job job, int minLevel, int slowdown, int minDrops, int maxDrops) {

    public CropRules {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(seed, "seed");
        Objects.requireNonNull(job, "job");
        if (slowdown < 1) {
            throw new IllegalArgumentException("Slowdown must be at least 1, got " + slowdown);
        }
        if (minDrops < 1 || maxDrops < minDrops) {
            throw new IllegalArgumentException("Drops must be 1 <= min <= max, got " + minDrops + "-" + maxDrops);
        }
    }

    /** The chance that one vanilla growth step happens. */
    public double growChance() {
        return 1.0 / slowdown;
    }
}
