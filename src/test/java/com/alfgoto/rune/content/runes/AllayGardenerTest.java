package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.blocktracking.CropGrowth;
import com.alfgoto.rune.gameplay.jobs.BlockXpRules;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.text.Rarity;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/** Allay Gardener: the Rune, the cooldown per Rank, and the bone-meal tag (x0.25 XP) on what it grows. */
class AllayGardenerTest {

    private ServerMock server;
    private RunePlugin plugin;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void isARareHoeRuneWithFiveRanks() {
        var rune = plugin.context().get(RuneRegistry.class).get(AllayGardenerModule.ID);
        assertEquals(Rarity.RARE, rune.rarity());
        assertEquals(Set.of(Fit.HOE), rune.fits());
        assertEquals(5, rune.maxRank().getAsInt());
    }

    @Test
    void rankNGrowsOneCropEverySixMinusNSeconds() {
        for (int rank = 1; rank <= 5; rank++) {
            assertEquals(6 - rank, AllayTrips.intervalSeconds(rank, 5, 1, 1), 1e-9);
        }
    }

    @Test
    void whatItGrowsGivesAQuarterXpWhenHarvested() {
        World world = server.addSimpleWorld("gardener");
        BlockTracker tracker = plugin.context().get(BlockTracker.class);
        Block wheat = world.getBlockAt(1, 64, 0);
        wheat.setType(Material.WHEAT);
        BloomModule.grow(tracker, wheat);
        Ageable data = (Ageable) wheat.getBlockData();
        assertEquals(1, data.getAge());
        assertTrue(CropGrowth.isBoosted(tracker, wheat));
        data.setAge(data.getMaximumAge());
        assertEquals(0.25, new BlockXpRules(0.25).multiplier(data, tracker.tags(wheat)));
    }
}
