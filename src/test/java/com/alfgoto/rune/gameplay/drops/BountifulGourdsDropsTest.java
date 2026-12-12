package com.alfgoto.rune.gameplay.drops;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.gameplay.items.ToolKind;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

/** Bountiful Gourds on real events (the percent maths is in {@link BountifulGourdsListenerTest}). */
class BountifulGourdsDropsTest extends DropTestBase {

    private BlockDropItemEvent harvest(Block block, double percent, ItemStack vanilla) {
        hold(ToolKind.HOE, BountifulGourdsListener.ID, percent);
        var listener = new BountifulGourdsListener(items, loadout, UNLUCKY);
        triggers.onBlockBreak(breakEvent(block));
        BlockDropItemEvent event = drops(block, vanilla);
        listener.apply(DropContext.of(event, triggers));
        return event;
    }

    @Test
    void aGrownPumpkinDropsMoreAtAHundredPercent() {
        var event = harvest(block(Material.PUMPKIN), 100, new ItemStack(Material.PUMPKIN));
        assertEquals(List.of("PUMPKIN x2"), result(event));
    }

    @Test
    void aGrownMelonGivesExtraSlices() {
        var event = harvest(block(Material.MELON), 100, new ItemStack(Material.MELON_SLICE, 5));
        assertEquals(List.of("MELON_SLICE x10"), result(event));
    }

    @Test
    void aPlacedPumpkinGivesNothingExtra() {
        Block pumpkin = block(Material.PUMPKIN);
        tag(pumpkin, BlockTag.PLACED);
        assertEquals(List.of("PUMPKIN x1"), result(harvest(pumpkin, 100, new ItemStack(Material.PUMPKIN))));
    }

    @Test
    void otherBlocksAreLeftAlone() {
        assertEquals(List.of("DIRT x1"), result(harvest(block(Material.DIRT), 100, new ItemStack(Material.DIRT))));
    }
}
