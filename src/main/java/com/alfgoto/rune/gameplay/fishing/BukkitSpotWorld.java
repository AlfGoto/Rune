package com.alfgoto.rune.gameplay.fishing;

import org.bukkit.HeightMap;
import org.bukkit.Material;
import org.bukkit.World;

/** {@link SpotWorld} backed by a real world. */
record BukkitSpotWorld(World world) implements SpotWorld {

    @Override
    public boolean isLoaded(int x, int z) {
        return world.isChunkLoaded(x >> 4, z >> 4);
    }

    @Override
    public boolean isLiquid(int x, int y, int z, Material liquid) {
        Material type = world.getBlockAt(x, y, z).getType();
        if (type == liquid) {
            return true;
        }
        // Plants and bubbles stand in water: the ocean floor is full of them.
        return liquid == Material.WATER
                && (type == Material.KELP
                        || type == Material.KELP_PLANT
                        || type == Material.SEAGRASS
                        || type == Material.TALL_SEAGRASS
                        || type == Material.BUBBLE_COLUMN);
    }

    @Override
    public boolean isOpen(int x, int y, int z) {
        return world.getBlockAt(x, y, z).getType().isAir();
    }

    @Override
    public boolean isSurface(int x, int y, int z) {
        // The heightmap counts water and solid blocks, not leaves: a tree over a river does not hide the sky.
        return world.getEnvironment() == World.Environment.NORMAL
                && world.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES) <= y;
    }

    @Override
    public String biomeAt(int x, int y, int z) {
        return world.getBlockAt(x, y, z).getBiome().getKey().toString();
    }
}
