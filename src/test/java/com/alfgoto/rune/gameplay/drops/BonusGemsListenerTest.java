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
import org.junit.jupiter.api.Test;

class BonusGemsListenerTest extends DropTestBase {

    private BlockDropItemEvent mine(Block block, double chance, DoubleSupplier random, ItemStack... vanilla) {
        hold(ToolKind.PICKAXE, BonusGemsListener.ID, chance);
        var listener = new BonusGemsListener(items, loadout, random);
        triggers.onBlockBreak(breakEvent(block));
        BlockDropItemEvent event = drops(block, vanilla);
        listener.apply(DropContext.of(event, triggers));
        return event;
    }

    @Test
    void aNaturalGemOreGivesOneMoreAtAHundredPercent() {
        var event = mine(block(Material.DIAMOND_ORE), 100, UNLUCKY, new ItemStack(Material.DIAMOND, 1));
        assertEquals(List.of("DIAMOND x2"), result(event));
    }

    @Test
    void aPlacedBlockGivesNothingExtra() {
        Block ore = block(Material.DIAMOND_ORE);
        tag(ore, BlockTag.PLACED);
        var event = mine(ore, 100, LUCKY, new ItemStack(Material.DIAMOND, 1));
        assertEquals(List.of("DIAMOND x1"), result(event));
    }

    @Test
    void aDropThatIsNotAGemIsLeftAlone() {
        var event = mine(block(Material.IRON_ORE), 100, LUCKY, new ItemStack(Material.RAW_IRON, 1));
        assertEquals(List.of("RAW_IRON x1"), result(event));
    }

    @Test
    void aboveAHundredPercentGivesSeveralAndTheRollDecidesTheRest() {
        var event = mine(block(Material.EMERALD_ORE), 250, LUCKY, new ItemStack(Material.EMERALD, 1));
        assertEquals(List.of("EMERALD x4"), result(event)); // 2 sure + 1 rolled
        event = mine(block(Material.EMERALD_ORE), 250, UNLUCKY, new ItemStack(Material.EMERALD, 1));
        assertEquals(List.of("EMERALD x3"), result(event));
    }

    @Test
    void oneRollPerBlockOnTheFirstGemStack() {
        var event = mine(
                block(Material.LAPIS_ORE),
                100,
                LUCKY,
                new ItemStack(Material.LAPIS_LAZULI, 4),
                new ItemStack(Material.DIAMOND, 1));
        assertEquals(List.of("LAPIS_LAZULI x5", "DIAMOND x1"), result(event));
    }

    @Test
    void aSilkTouchBlockIsNotAGem() {
        var event = mine(block(Material.DIAMOND_ORE), 100, LUCKY, new ItemStack(Material.DIAMOND_ORE, 1));
        assertEquals(List.of("DIAMOND_ORE x1"), result(event));
    }
}
