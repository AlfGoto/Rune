package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
}
