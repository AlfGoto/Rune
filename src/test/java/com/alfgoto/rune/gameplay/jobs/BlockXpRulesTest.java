package com.alfgoto.rune.gameplay.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.BlockData;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.junit.jupiter.api.Test;

class BlockXpRulesTest {

    private final BlockXpRules rules = new BlockXpRules(0.25);

    @Test
    void untaggedBlockGivesFullXp() {
        assertEquals(1, rules.multiplier(Material.DIAMOND_ORE, Set.of()));
    }

    @Test
    void naturalGrowthGivesFullXp() {
        assertEquals(1, rules.multiplier(Material.OAK_LOG, Set.of(BlockTag.GROWN_NATURAL)));
    }

    @Test
    void placedBlockGivesNothing() {
        assertEquals(0, rules.multiplier(Material.DIAMOND_ORE, Set.of(BlockTag.PLACED)));
    }

    @Test
    void placedObsidianGivesNothing() {
        assertEquals(0, rules.multiplier(Material.OBSIDIAN, Set.of(BlockTag.PLACED)));
    }

    @Test
    void fluidMadeBlockGivesNothing() {
        assertEquals(0, rules.multiplier(Material.COBBLESTONE, Set.of(BlockTag.FLUID)));
        assertEquals(0, rules.multiplier(Material.BASALT, Set.of(BlockTag.FLUID)));
    }

    @Test
    void fluidMadeObsidianKeepsItsXp() {
        assertEquals(1, rules.multiplier(Material.OBSIDIAN, Set.of(BlockTag.FLUID)));
    }

    @Test
    void boneMealGrownBlockGivesTheConfiguredFraction() {
        assertEquals(0.25, rules.multiplier(Material.OAK_LOG, Set.of(BlockTag.GROWN_BONEMEAL)));
        assertEquals(0.5, new BlockXpRules(0.5).multiplier(Material.OAK_LOG, Set.of(BlockTag.GROWN_BONEMEAL)));
    }

    @Test
    void youngCropGivesNothingAndGrownCropGivesFullXpEvenWhenPlanted() {
        MockBukkit.mock();
        try {
            Ageable wheat = (Ageable) Material.WHEAT.createBlockData();
            wheat.setAge(wheat.getMaximumAge() - 1);
            assertEquals(0, rules.multiplier(wheat, Set.of(BlockTag.PLACED)));
            wheat.setAge(wheat.getMaximumAge());
            assertEquals(1, rules.multiplier(wheat, Set.of(BlockTag.PLACED)));
            assertEquals(0.25, rules.multiplier(wheat, Set.of(BlockTag.GROWN_BONEMEAL)));
            Ageable wart = (Ageable) Material.NETHER_WART.createBlockData();
            assertEquals(0, rules.multiplier(wart, Set.of()));
            wart.setAge(wart.getMaximumAge());
            assertEquals(1, rules.multiplier(wart, Set.of(BlockTag.PLACED)));
        } finally {
            MockBukkit.unmock();
        }
    }

    @Test
    void flowerPlantsNeedGrowthNotPlacing() {
        MockBukkit.mock();
        try {
            BlockData data = Material.TORCHFLOWER.createBlockData();
            assertEquals(0, rules.multiplier(data, Set.of(BlockTag.PLACED)));
            assertEquals(0, rules.multiplier(data, Set.of()));
            assertEquals(1, rules.multiplier(data, Set.of(BlockTag.GROWN_NATURAL)));
        } finally {
            MockBukkit.unmock();
        }
    }
}
