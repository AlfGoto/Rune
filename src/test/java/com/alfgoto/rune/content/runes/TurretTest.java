package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import org.bukkit.block.BlockFace;
import org.junit.jupiter.api.Test;

class TurretTest {

    @Test
    void theTopOfABlockIsGround() {
        assertTrue(TurretModule.standsOnGround(BlockFace.UP));
    }

    @Test
    void aWallACeilingOrNothingPutsItAtTheFeet() {
        assertFalse(TurretModule.standsOnGround(BlockFace.NORTH));
        assertFalse(TurretModule.standsOnGround(BlockFace.DOWN));
        assertFalse(TurretModule.standsOnGround(null));
    }

    @Test
    void multishotPicksDifferentMobs() {
        for (int i = 0; i < 50; i++) {
            List<Integer> chosen = TurretModule.pickDifferent(List.of(1, 2, 3, 4, 5), 3);
            assertEquals(3, chosen.size());
            assertEquals(3, new HashSet<>(chosen).size());
        }
    }

    @Test
    void fewerMobsThanShotsMeansFewerShots() {
        assertEquals(2, TurretModule.pickDifferent(List.of(1, 2), 4).size());
    }
}
