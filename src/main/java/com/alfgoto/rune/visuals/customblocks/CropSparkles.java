package com.alfgoto.rune.visuals.customblocks;

import com.alfgoto.rune.foundations.customblocks.CustomBlock;
import com.alfgoto.rune.foundations.customblocks.CustomBlocks;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Chunk;
import org.bukkit.Color;
import org.bukkit.Particle;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/**
 * A few gold sparkles on Custom crops near each player (ADR 0006: a Custom crop looks like its vanilla crop, so
 * this is how players spot it). Each player only sees their own, a handful per pulse, so a big field costs little.
 */
final class CropSparkles implements Runnable {

    private static final Particle.DustOptions GOLD = new Particle.DustOptions(Color.fromRGB(255, 205, 40), 0.9f);

    private final Server server;
    private final CustomBlocks blocks;
    private final int chunkRadius;
    private final int maxPerPlayer;
    private final double chance;

    CropSparkles(Server server, CustomBlocks blocks, int chunkRadius, int maxPerPlayer, double chance) {
        this.server = server;
        this.blocks = blocks;
        this.chunkRadius = chunkRadius;
        this.maxPerPlayer = maxPerPlayer;
        this.chance = chance;
    }

    @Override
    public void run() {
        List<CustomBlock> crops = blocks.all().stream().filter(CustomBlock::isCrop).toList();
        if (crops.isEmpty()) {
            return;
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (Player player : server.getOnlinePlayers()) {
            World world = player.getWorld();
            int centerX = player.getLocation().getBlockX() >> 4;
            int centerZ = player.getLocation().getBlockZ() >> 4;
            List<Block> near = new ArrayList<>();
            for (int x = centerX - chunkRadius; x <= centerX + chunkRadius; x++) {
                for (int z = centerZ - chunkRadius; z <= centerZ + chunkRadius; z++) {
                    if (!world.isChunkLoaded(x, z)) {
                        continue;
                    }
                    Chunk chunk = world.getChunkAt(x, z);
                    for (CustomBlock crop : crops) {
                        near.addAll(blocks.crops(chunk, crop));
                    }
                }
            }
            int shown = 0;
            for (Block block : near) {
                if (shown >= maxPerPlayer) {
                    break;
                }
                if (random.nextDouble() >= chance) {
                    continue;
                }
                player.spawnParticle(Particle.DUST, block.getLocation().add(0.5, 0.4, 0.5), 2, 0.25, 0.2, 0.25, 0,
                        GOLD);
                shown++;
            }
        }
    }
}
