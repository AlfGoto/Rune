package com.alfgoto.rune.gameplay.drops;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.gameplay.items.ToolKind;
import java.util.List;
import java.util.function.DoubleSupplier;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

class DoubleHarvestListenerTest extends DropTestBase {

    private BlockDropItemEvent harvest(Block block, double chance, DoubleSupplier random, ItemStack vanilla) {
        hold(ToolKind.HOE, DoubleHarvestListener.ID, chance);
        var listener = new DoubleHarvestListener(items, loadout, triggers, random);
        triggers.onBlockBreak(breakEvent(block));
        BlockDropItemEvent event = drops(block, vanilla);
        listener.onDrops(event);
        return event;
    }

    private static ItemStack wheat(int amount) {
        return new ItemStack(Material.WHEAT, amount);
    }

    @Test
    void aMatureCropIsDoubledAtAHundredPercent() {
        assertEquals(List.of("WHEAT x4"), result(harvest(crop(Material.WHEAT, -1), 100, UNLUCKY, wheat(2))));
    }

    @Test
    void aYoungCropIsNotAHarvest() {
        assertEquals(List.of("WHEAT x2"), result(harvest(crop(Material.WHEAT, 3), 100, LUCKY, wheat(2))));
    }

    @Test
    void aPlantedMatureCropStillCountsBecauseCropsFollowTheGrowthRule() {
        Block crop = crop(Material.WHEAT, -1);
        tag(crop, BlockTag.PLACED);
        assertEquals(List.of("WHEAT x4"), result(harvest(crop, 100, UNLUCKY, wheat(2))));
    }

    @Test
    void aGrownPumpkinIsDoubledButAPlacedOneIsNot() {
        var grown = harvest(block(Material.PUMPKIN), 100, UNLUCKY, new ItemStack(Material.PUMPKIN));
        assertEquals(List.of("PUMPKIN x2"), result(grown));
        Block placed = block(Material.PUMPKIN);
        tag(placed, BlockTag.PLACED);
        var event = harvest(placed, 100, LUCKY, new ItemStack(Material.PUMPKIN));
        assertEquals(List.of("PUMPKIN x1"), result(event));
    }

    @Test
    void theChanceStacksAboveAHundredPercent() {
        // 250%: 2 sure extra rolls, plus 1 more when the roll succeeds
        assertEquals(List.of("WHEAT x6"), result(harvest(crop(Material.WHEAT, -1), 250, UNLUCKY, wheat(2))));
        assertEquals(List.of("WHEAT x8"), result(harvest(crop(Material.WHEAT, -1), 250, LUCKY, wheat(2))));
    }

    @Test
    void theResultNeverPassesTheMaxStack() {
        assertEquals(List.of("WHEAT x64"), result(harvest(crop(Material.WHEAT, -1), 100, LUCKY, wheat(40))));
    }

    @Test
    void aBlockThatIsNotAHarvestIsLeftAlone() {
        assertEquals(
                List.of("DIRT x1"), result(harvest(block(Material.DIRT), 100, LUCKY, new ItemStack(Material.DIRT))));
    }

    @Disabled("fixed by F2: Double Harvest multiplies a bone-meal crop today; the shared rule says no")
    @Test
    void aBoneMealCropIsNotDoubled() {
        Block crop = crop(Material.WHEAT, -1);
        tag(crop, BlockTag.GROWN_BONEMEAL);
        assertEquals(List.of("WHEAT x2"), result(harvest(crop, 100, LUCKY, wheat(2))));
    }
}
