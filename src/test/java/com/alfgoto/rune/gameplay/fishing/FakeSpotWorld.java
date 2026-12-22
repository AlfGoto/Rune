package com.alfgoto.rune.gameplay.fishing;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.bukkit.Material;

/** A world made of boxes of water in the air. Reading an unloaded column fails the test. */
final class FakeSpotWorld implements SpotWorld {

    /** Surface height of {@link #pool}. */
    static final int SEA = 62;

    private record Pos(int x, int y, int z) {}

    private final Set<Pos> water = new HashSet<>();
    private final Set<Pos> solid = new HashSet<>();
    String biome = "minecraft:ocean";
    /** Columns with x above this are not loaded. */
    int loadedMaxX = Integer.MAX_VALUE;

    int blockReads;

    /** Water from x/z {@code min} to {@code max}, {@code depth} deep, surface at {@link #SEA}. */
    FakeSpotWorld pool(int minX, int maxX, int minZ, int maxZ, int depth) {
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                for (int d = 0; d < depth; d++) {
                    water.add(new Pos(x, SEA - d, z));
                }
            }
        }
        return this;
    }

    void cover(int x, int z) {
        solid.add(new Pos(x, SEA + 1, z));
    }

    void drain() {
        water.clear();
    }

    @Override
    public boolean isLoaded(int x, int z) {
        return x <= loadedMaxX;
    }

    @Override
    public boolean isLiquid(int x, int y, int z, Material liquid) {
        read(x, z);
        return liquid == Material.WATER && water.contains(new Pos(x, y, z));
    }

    @Override
    public boolean isOpen(int x, int y, int z) {
        read(x, z);
        Pos pos = new Pos(x, y, z);
        return !water.contains(pos) && !solid.contains(pos);
    }

    @Override
    public String biomeAt(int x, int y, int z) {
        read(x, z);
        return biome;
    }

    private void read(int x, int z) {
        assertTrue(isLoaded(x, z), "read an unloaded column: " + x + " " + z);
        blockReads++;
    }
}
