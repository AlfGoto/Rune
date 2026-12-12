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

class TripleLogsListenerTest extends DropTestBase {

    private BlockDropItemEvent chop(Block block, double chance, DoubleSupplier random) {
        hold(ToolKind.AXE, TripleLogsListener.ID, chance);
        var listener = new TripleLogsListener(items, loadout, random);
        triggers.onBlockBreak(breakEvent(block));
        BlockDropItemEvent event = drops(block, new ItemStack(Material.OAK_LOG, 1));
        listener.apply(DropContext.of(event, triggers));
        return event;
    }

    @Test
    void aNaturalLogIsTripledAtAHundredPercent() {
        assertEquals(List.of("OAK_LOG x3"), result(chop(block(Material.OAK_LOG), 100, UNLUCKY)));
    }

    @Test
    void aPlacedLogIsLeftAlone() {
        Block log = block(Material.OAK_LOG);
        tag(log, BlockTag.PLACED);
        assertEquals(List.of("OAK_LOG x1"), result(chop(log, 100, LUCKY)));
    }

    @Test
    void aBlockThatIsNotALogIsLeftAlone() {
        assertEquals(List.of("OAK_LOG x1"), result(chop(block(Material.STONE), 100, LUCKY)));
    }

    @Test
    void underAHundredPercentTheRollDecides() {
        assertEquals(List.of("OAK_LOG x3"), result(chop(block(Material.OAK_LOG), 40, LUCKY)));
        assertEquals(List.of("OAK_LOG x1"), result(chop(block(Material.OAK_LOG), 40, UNLUCKY)));
    }

    @Test
    void aboveAHundredPercentItTriplesNeverMore() {
        assertEquals(List.of("OAK_LOG x3"), result(chop(block(Material.OAK_LOG), 300, LUCKY)));
    }
}
