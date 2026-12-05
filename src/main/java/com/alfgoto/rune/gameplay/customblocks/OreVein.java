package com.alfgoto.rune.gameplay.customblocks;

import java.util.Objects;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.World;

/**
 * Where a solid Custom Block generates in new chunks (ADR 0006). Old chunks are never changed.
 *
 * @param blockId the solid Custom Block
 * @param environment the dimension (normal = Overworld, nether, the end)
 * @param replaces the blocks a vein may replace (deepslate, netherrack...)
 * @param minY lowest Y, inclusive
 * @param maxY highest Y, inclusive
 * @param chance chance that a chunk gets one vein, from 0 to 1
 * @param minSize blocks in a vein, at least
 * @param maxSize blocks in a vein, at most
 */
public record OreVein(
        String blockId,
        World.Environment environment,
        Set<Material> replaces,
        int minY,
        int maxY,
        double chance,
        int minSize,
        int maxSize) {

    public OreVein {
        Objects.requireNonNull(blockId, "blockId");
        Objects.requireNonNull(environment, "environment");
        replaces = Set.copyOf(replaces);
        if (maxY < minY) {
            throw new IllegalArgumentException("max-y must be >= min-y, got " + minY + ".." + maxY);
        }
        if (!(chance >= 0 && chance <= 1)) {
            throw new IllegalArgumentException("chance must be from 0 to 1, got " + chance);
        }
        if (minSize < 1 || maxSize < minSize) {
            throw new IllegalArgumentException("size must be 1 <= min <= max, got " + minSize + ".." + maxSize);
        }
    }
}
