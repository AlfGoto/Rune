package com.alfgoto.rune.gameplay.customblocks;

import com.alfgoto.rune.foundations.customblocks.CustomBlocks;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.generator.WorldInfo;

/**
 * Every {@link OreVein}, and the populator that places them while a new chunk generates. Content adds the veins;
 * the populator reads them when a chunk generates (so veins added after it was attached still count).
 */
public final class OreVeins extends BlockPopulator {

    private static final BlockFace[] STEPS = {
        BlockFace.UP, BlockFace.DOWN, BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST
    };

    private final CustomBlocks blocks;
    private final List<OreVein> veins = new CopyOnWriteArrayList<>();

    public OreVeins(CustomBlocks blocks) {
        this.blocks = blocks;
    }

    public void add(OreVein vein) {
        veins.add(vein);
    }

    public List<OreVein> all() {
        return List.copyOf(veins);
    }

    @Override
    public void populate(WorldInfo world, Random random, int chunkX, int chunkZ, LimitedRegion region) {
        for (OreVein vein : veins) {
            if (vein.environment() != world.getEnvironment() || random.nextDouble() >= vein.chance()) {
                continue;
            }
            var custom = blocks.find(vein.blockId());
            if (custom.isEmpty() || !custom.get().isSolid()) {
                continue;
            }
            int minY = Math.max(vein.minY(), world.getMinHeight());
            int maxY = Math.min(vein.maxY(), world.getMaxHeight() - 1);
            if (maxY < minY) {
                continue;
            }
            BlockData data = CustomBlocks.data(custom.get());
            int x = (chunkX << 4) + random.nextInt(16);
            int y = minY + random.nextInt(maxY - minY + 1);
            int z = (chunkZ << 4) + random.nextInt(16);
            int size = vein.minSize() + random.nextInt(vein.maxSize() - vein.minSize() + 1);
            // A short random walk from the start: a small clump, like a vanilla ore blob.
            for (int placed = 0, tries = 0; placed < size && tries < size * 4; tries++) {
                if (y >= minY && y <= maxY && region.isInRegion(x, y, z)
                        && vein.replaces().contains(region.getType(x, y, z))) {
                    region.setBlockData(x, y, z, data);
                    placed++;
                }
                BlockFace step = STEPS[random.nextInt(STEPS.length)];
                x += step.getModX();
                y += step.getModY();
                z += step.getModZ();
            }
        }
    }
}
