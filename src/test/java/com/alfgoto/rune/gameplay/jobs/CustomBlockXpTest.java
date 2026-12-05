package com.alfgoto.rune.gameplay.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.blocktracking.PdcBlockTracker;
import com.alfgoto.rune.foundations.customblocks.CustomBlock;
import com.alfgoto.rune.foundations.customblocks.CustomBlocks;
import com.alfgoto.rune.foundations.triggers.Triggers;
import com.alfgoto.rune.storage.PlayerStorage;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** A Custom Block gives its own Job XP, never its vanilla disguise's (ADR 0006). */
class CustomBlockXpTest {

    private final Job farming = Job.builder("farming").build();

    private ServerMock server;
    private World world;
    private PlayerMock player;
    private JobProgress progress;
    private CustomBlocks blocks;
    private CustomBlock goldenCarrot;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("w");
        player = server.addPlayer();
        BlockTracker tracker = new PdcBlockTracker("rune");
        progress = new JobProgress(new MemoryStorage(), new LevelCurve(50, 1.3), new LevelCurve(200, 1.3));
        blocks = new CustomBlocks("rune");
        goldenCarrot = blocks.register(CustomBlock.crop("golden_carrot", Material.CARROTS));

        BlockActions actions = new BlockActions();
        actions.register(Material.CARROTS, new BlockAction(farming, 1));
        actions.registerCustom("golden_carrot", new BlockAction(farming, 10));

        Plugin plugin = MockBukkit.createMockPlugin();
        server.getPluginManager().registerEvents(new Triggers(server), plugin);
        server.getPluginManager().registerEvents(
                new BlockActionListener(actions, new BlockXpRules(0.25), tracker, progress, blocks), plugin);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private Block carrots(int x, boolean ripe) {
        Block block = world.getBlockAt(x, 64, 0);
        block.setType(Material.CARROTS);
        Ageable data = (Ageable) block.getBlockData();
        data.setAge(ripe ? data.getMaximumAge() : 0);
        block.setBlockData(data);
        return block;
    }

    private double xpAfterBreaking(Block block) {
        server.getPluginManager().callEvent(new BlockBreakEvent(block, player));
        return progress.jobXp(player.getUniqueId(), farming);
    }

    @Test
    void aRipeGoldenCarrotGivesItsOwnXp() {
        Block block = carrots(0, true);
        blocks.mark(block, goldenCarrot);
        assertEquals(10, xpAfterBreaking(block), 1e-9);
    }

    @Test
    void aYoungGoldenCarrotGivesNothing() {
        Block block = carrots(0, false);
        blocks.mark(block, goldenCarrot);
        assertEquals(0, xpAfterBreaking(block), 1e-9);
    }

    @Test
    void aVanillaCarrotKeepsItsXp() {
        assertEquals(1, xpAfterBreaking(carrots(1, true)), 1e-9);
    }

    private static final class MemoryStorage implements PlayerStorage {
        private final Map<String, String> data = new HashMap<>();

        @Override
        public Optional<String> get(UUID player, String key) {
            return Optional.ofNullable(data.get(player + key));
        }

        @Override
        public void set(UUID player, String key, String value) {
            data.put(player + key, value);
        }

        @Override
        public void remove(UUID player, String key) {
            data.remove(player + key);
        }
    }
}
