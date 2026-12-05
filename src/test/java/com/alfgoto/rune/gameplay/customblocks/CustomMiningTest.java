package com.alfgoto.rune.gameplay.customblocks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.gameplay.items.HarvestTier;
import com.alfgoto.rune.gameplay.items.ToolKind;
import java.util.Optional;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class CustomMiningTest {

    private final SolidRules tungsten = new SolidRules("tungsten_ore", 10, HarvestTier.IRON, "tungsten_ore", true);

    /** Ticks to break: 1 / (progress per tick). */
    private static double ticks(double perTick) {
        return 1 / perTick;
    }

    @Test
    void vanillaToolsAreRecognised() {
        assertEquals(Optional.of(new ToolPower(ToolKind.PICKAXE, 8, 2)), ToolPower.vanilla(Material.DIAMOND_PICKAXE));
        assertEquals(Optional.of(new ToolPower(ToolKind.PICKAXE, 6, 1)), ToolPower.vanilla(Material.IRON_PICKAXE));
        assertEquals(Optional.of(new ToolPower(ToolKind.AXE, 6, 1)), ToolPower.vanilla(Material.IRON_AXE));
        assertEquals(Optional.empty(), ToolPower.vanilla(Material.IRON_SWORD));
        assertEquals(Optional.empty(), ToolPower.vanilla(Material.STONE));
    }

    @Test
    void aPickaxeMinesItLikeABlockOfItsHardness() {
        Optional<ToolPower> diamond = Optional.of(new ToolPower(ToolKind.PICKAXE, 8, 2));
        double noteBlockByHand = 1 / CustomMiningListener.NOTE_BLOCK_HARDNESS / 30;
        double perTick = noteBlockByHand * CustomMiningListener.factor(tungsten, diamond);
        // A diamond pickaxe (speed 8) on hardness 10: 8 / 10 / 30 per tick = 37.5 ticks.
        assertEquals(37.5, ticks(perTick), 1e-9);
        assertTrue(CustomMiningListener.harvests(tungsten, diamond));
    }

    @Test
    void belowTheTierItIsSlowAndDropsNothing() {
        Optional<ToolPower> stone = Optional.of(new ToolPower(ToolKind.PICKAXE, 4, 0));
        double noteBlockByHand = 1 / CustomMiningListener.NOTE_BLOCK_HARDNESS / 30;
        assertEquals(250, ticks(noteBlockByHand * CustomMiningListener.factor(tungsten, stone)), 1e-9);
        assertFalse(CustomMiningListener.harvests(tungsten, stone));
    }

    @Test
    void anAxeLosesTheSpeedItHasOnANoteBlock() {
        Optional<ToolPower> axe = Optional.of(new ToolPower(ToolKind.AXE, 8, 2));
        double noteBlockWithAxe = 8 / CustomMiningListener.NOTE_BLOCK_HARDNESS / 30;
        // Like the hand: 1 / 10 / 100 per tick = 1000 ticks, no drops.
        assertEquals(1000, ticks(noteBlockWithAxe * CustomMiningListener.factor(tungsten, axe)), 1e-6);
        assertFalse(CustomMiningListener.harvests(tungsten, axe));
        assertFalse(CustomMiningListener.harvests(tungsten, Optional.empty()));
    }

    @Test
    void cropGrowsOneStepInSlowdown() {
        CropRules crop = new CropRules("golden_carrot", Material.GOLDEN_CARROT,
                com.alfgoto.rune.gameplay.jobs.Job.builder("farming").build(), 20, 10, 2, 4);
        assertEquals(0.1, crop.growChance(), 1e-9);
    }
}
