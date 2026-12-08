package com.alfgoto.rune.gameplay.excavation;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class BrushXpListenerTest {

    @Test
    void revealedNaturalBlockPays() {
        assertTrue(BrushXpListener.pays(Material.SUSPICIOUS_SAND, Material.SAND, Set.of()));
        assertTrue(BrushXpListener.pays(Material.SUSPICIOUS_GRAVEL, Material.GRAVEL, Set.of()));
    }

    @Test
    void placedBlockGivesNothing() {
        assertFalse(BrushXpListener.pays(Material.SUSPICIOUS_SAND, Material.SAND, Set.of(BlockTag.PLACED)));
    }

    @Test
    void brokenBlockGivesNothing() {
        assertFalse(BrushXpListener.pays(Material.SUSPICIOUS_SAND, Material.AIR, Set.of()));
    }

    @Test
    void wrongResultGivesNothing() {
        assertFalse(BrushXpListener.pays(Material.SUSPICIOUS_SAND, Material.GRAVEL, Set.of()));
    }
}
