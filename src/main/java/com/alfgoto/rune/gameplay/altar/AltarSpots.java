package com.alfgoto.rune.gameplay.altar;

import java.util.Optional;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;

/** Finds where an altar or one of its mobs can stand. */
interface AltarSpots {

    /** The surface spot of the column {@code x, z}: the block above the highest solid ground. Empty = none. */
    Optional<Location> surface(World world, int x, int z);

    /** A free spot in the column of {@code around}, at most 3 blocks up or down. Empty = none. */
    Optional<Location> near(Location around);

    /** The real world. Never loads a chunk. */
    static AltarSpots world() {
        return new AltarSpots() {
            @Override
            public Optional<Location> surface(World world, int x, int z) {
                if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                    return Optional.empty();
                }
                Block ground = world.getHighestBlockAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES);
                return standsOn(ground) ? Optional.of(ground.getLocation().add(0.5, 1, 0.5)) : Optional.empty();
            }

            @Override
            public Optional<Location> near(Location around) {
                if (!around.getWorld().isChunkLoaded(around.getBlockX() >> 4, around.getBlockZ() >> 4)) {
                    return Optional.empty();
                }
                for (int dy : new int[] {0, 1, -1, 2, -2, 3, -3}) {
                    Block ground = around.getBlock().getRelative(0, dy - 1, 0);
                    if (standsOn(ground)) {
                        return Optional.of(ground.getLocation().add(0.5, 1, 0.5));
                    }
                }
                return Optional.empty();
            }

            private boolean standsOn(Block ground) {
                Block feet = ground.getRelative(0, 1, 0);
                Block head = ground.getRelative(0, 2, 0);
                return ground.getType().isSolid()
                        && feet.isPassable()
                        && !feet.isLiquid()
                        && head.isPassable()
                        && !head.isLiquid();
            }
        };
    }
}
