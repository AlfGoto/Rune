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

class TripleOresListenerTest extends DropTestBase {

    private BlockDropItemEvent mine(Block block, double chance, DoubleSupplier random) {
        hold(ToolKind.PICKAXE, TripleOresListener.ID, chance);
        var listener = new TripleOresListener(items, loadout, random);
        triggers.onBlockBreak(breakEvent(block));
        BlockDropItemEvent event = drops(block, new ItemStack(Material.RAW_IRON, 2));
        listener.apply(DropContext.of(event, triggers));
        return event;
    }

    @Test
    void aNaturalOreIsTripledAtAHundredPercent() {
        assertEquals(List.of("RAW_IRON x6"), result(mine(block(Material.IRON_ORE), 100, UNLUCKY)));
    }

    @Test
    void aPlacedOreIsLeftAlone() {
        Block ore = block(Material.IRON_ORE);
        tag(ore, BlockTag.PLACED);
        assertEquals(List.of("RAW_IRON x2"), result(mine(ore, 100, LUCKY)));
    }

    @Test
    void aBlockThatIsNotAnOreIsLeftAlone() {
        assertEquals(List.of("RAW_IRON x2"), result(mine(block(Material.STONE), 100, LUCKY)));
    }

    @Test
    void underAHundredPercentTheRollDecides() {
        assertEquals(List.of("RAW_IRON x6"), result(mine(block(Material.IRON_ORE), 40, LUCKY)));
        assertEquals(List.of("RAW_IRON x2"), result(mine(block(Material.IRON_ORE), 40, UNLUCKY)));
    }

    @Test
    void aboveAHundredPercentItTriplesNeverMore() {
        assertEquals(List.of("RAW_IRON x6"), result(mine(block(Material.IRON_ORE), 250, LUCKY)));
    }

    @Test
    void noTraitNoChange() {
        hold(ToolKind.PICKAXE);
        var listener = new TripleOresListener(items, loadout, LUCKY);
        Block ore = block(Material.IRON_ORE);
        triggers.onBlockBreak(breakEvent(ore));
        BlockDropItemEvent event = drops(ore, new ItemStack(Material.RAW_IRON, 2));
        listener.apply(DropContext.of(event, triggers));
        assertEquals(List.of("RAW_IRON x2"), result(event));
    }
}
