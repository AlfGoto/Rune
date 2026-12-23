package com.alfgoto.rune.gameplay.finds;

import com.alfgoto.rune.gameplay.jobs.Job;
import java.util.Objects;
import java.util.Set;
import org.bukkit.Material;
import org.jetbrains.annotations.Nullable;

/**
 * One Find (CONTEXT.md): which blocks can drop it, where, and how likely. Read from {@code finds.<id>} in the config.
 *
 * @param id the item id (also the config key)
 * @param chance chance per roll, from 0 to 1 (1/200 = 0.005); for {@link FindSource#CATCH}, the weight among the
 *               Finds of one catch
 * @param blocks the blocks that can drop it (for a Felled Tree: the log of its base)
 * @param biomes biome keys (e.g. {@code beach}) the block must be in; empty = anywhere
 * @param thunderstorm true = drops only while the world has a thunderstorm
 * @param minY lowest block Y that can drop it (inclusive)
 * @param maxY highest block Y that can drop it (inclusive); -1 = "below Y 0"
 * @param source where it rolls (a block, a Felled Tree, leaves, a Harvest)
 * @param job the Job it belongs to (its per-Job settings apply); null = none
 */
public record FindDef(
        String id,
        double chance,
        Set<Material> blocks,
        Set<String> biomes,
        boolean thunderstorm,
        int minY,
        int maxY,
        FindSource source,
        @Nullable Job job) {

    public FindDef {
        blocks = Set.copyOf(blocks);
        biomes = Set.copyOf(biomes);
        Objects.requireNonNull(source, "source");
    }

    public FindDef(
            String id,
            double chance,
            Set<Material> blocks,
            Set<String> biomes,
            boolean thunderstorm,
            int minY,
            int maxY) {
        this(id, chance, blocks, biomes, thunderstorm, minY, maxY, FindSource.BLOCK, null);
    }

    public FindDef(String id, double chance, Set<Material> blocks, Set<String> biomes) {
        this(id, chance, blocks, biomes, false, Integer.MIN_VALUE, Integer.MAX_VALUE);
    }

    /** True when {@code block} at a place with biome key {@code biome} can drop this Find. */
    public boolean accepts(Material block, String biome, int y) {
        return blocks.contains(block) && (biomes.isEmpty() || biomes.contains(biome)) && y >= minY && y <= maxY;
    }
}
