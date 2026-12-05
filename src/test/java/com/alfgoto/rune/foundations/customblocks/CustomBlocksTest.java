package com.alfgoto.rune.foundations.customblocks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class CustomBlocksTest {

    private World world;
    private CustomBlocks blocks;
    private CustomBlock goldenCarrot;

    @BeforeEach
    void setUp() {
        ServerMock server = MockBukkit.mock();
        world = server.addSimpleWorld("w");
        blocks = new CustomBlocks("rune");
        goldenCarrot = blocks.register(CustomBlock.crop("golden_carrot", Material.CARROTS));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void reservedNotesAreTheFiveHighest() {
        assertFalse(ReservedNotes.isReserved(19));
        assertTrue(ReservedNotes.isReserved(20));
        assertTrue(ReservedNotes.isReserved(24));
        assertFalse(ReservedNotes.isReserved(25));
        assertEquals(19, ReservedNotes.LAST_VANILLA);
    }

    @Test
    void aSolidNeedsAReservedNoteAndACropAVanillaCrop() {
        assertThrows(IllegalArgumentException.class, () -> CustomBlock.solid("bad", 3));
        assertThrows(IllegalArgumentException.class, () -> CustomBlock.crop("bad", Material.STONE));
        assertThrows(IllegalArgumentException.class, () -> CustomBlock.solid("Bad Id", 20));
    }

    @Test
    void idsAndNotesAreUnique() {
        blocks.register(CustomBlock.solid("tungsten_ore", 20));
        assertThrows(IllegalStateException.class, () -> blocks.register(CustomBlock.crop("golden_carrot",
                Material.WHEAT)));
        assertThrows(IllegalStateException.class, () -> blocks.register(CustomBlock.solid("other_ore", 20)));
    }

    @Test
    void aPlantedCropIsFoundUntilItsTagIsCleared() {
        Block block = world.getBlockAt(2, 64, 3);
        blocks.place(block, goldenCarrot);
        assertEquals(Material.CARROTS, block.getType());
        assertEquals(Optional.of(goldenCarrot), blocks.at(block));
        assertEquals(List.of(block), blocks.crops(block.getChunk(), goldenCarrot));

        blocks.clear(block);
        assertTrue(blocks.at(block).isEmpty());
        assertTrue(blocks.crops(block.getChunk(), goldenCarrot).isEmpty());
    }

    @Test
    void aTagOnABlockThatIsNoLongerTheCropIsIgnored() {
        Block block = world.getBlockAt(2, 64, 3);
        blocks.place(block, goldenCarrot);
        block.setType(Material.AIR); // trampled, washed away...
        assertTrue(blocks.at(block).isEmpty());
        assertTrue(blocks.crops(block.getChunk(), goldenCarrot).isEmpty());
    }

    @Test
    void theTagLivesInTheChunkSoItSurvivesARestart() {
        Block block = world.getBlockAt(-5, 70, 9);
        blocks.place(block, goldenCarrot);
        CustomBlocks afterRestart = new CustomBlocks("rune");
        afterRestart.register(CustomBlock.crop("golden_carrot", Material.CARROTS));
        assertEquals("golden_carrot", afterRestart.at(block).orElseThrow().id());
    }

    @Test
    void aVanillaCropNextToItIsNotCustom() {
        Block planted = world.getBlockAt(0, 64, 0);
        Block vanilla = world.getBlockAt(1, 64, 0);
        blocks.place(planted, goldenCarrot);
        vanilla.setType(Material.CARROTS);
        assertTrue(blocks.at(vanilla).isEmpty());
    }
}
