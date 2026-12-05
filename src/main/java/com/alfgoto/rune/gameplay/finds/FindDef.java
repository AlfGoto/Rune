package com.alfgoto.rune.gameplay.finds;

import java.util.Set;
import org.bukkit.Material;

/**
 * One Find (CONTEXT.md): which natural blocks can drop it, where, and how likely. Read from {@code finds.<id>} in
 * the config.
 *
 * @param id the item id (also the config key)
 * @param chance chance per natural block dug, from 0 to 1 (1/200 = 0.005)
 * @param blocks the blocks that can drop it
 * @param biomes biome keys (e.g. {@code beach}) the block must be in; empty = anywhere
 * @param thunderstorm true = drops only while the world has a thunderstorm
 */
public record FindDef(String id, double chance, Set<Material> blocks, Set<String> biomes, boolean thunderstorm) {

    public FindDef {
        blocks = Set.copyOf(blocks);
        biomes = Set.copyOf(biomes);
    }

    public FindDef(String id, double chance, Set<Material> blocks, Set<String> biomes) {
        this(id, chance, blocks, biomes, false);
    }

    /** True when {@code block} at a place with biome key {@code biome} can drop this Find. */
    public boolean accepts(Material block, String biome) {
        return blocks.contains(block) && (biomes.isEmpty() || biomes.contains(biome));
    }
}
