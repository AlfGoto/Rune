package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class ExcavationRunesModuleTest {

    @Test
    void hasTheFiveBlocks() {
        assertEquals(5, ExcavationRunesModule.BLOCKS.size());
    }

    @Test
    void eachRuneSpeedsOnlyItsBlock() {
        assertTrue(ExcavationRunesModule.BLOCKS.get("sand").contains(Material.SAND));
        assertTrue(ExcavationRunesModule.BLOCKS.get("dirt").contains(Material.GRASS_BLOCK));
        assertFalse(ExcavationRunesModule.BLOCKS.get("sand").contains(Material.DIRT));
        assertFalse(ExcavationRunesModule.BLOCKS.get("gravel").contains(Material.CLAY));
    }
}
