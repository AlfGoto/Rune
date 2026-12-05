package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.bukkit.block.BlockFace;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

class SandwormListenerTest {

    @Test
    void tunnelRunsAlongTheStrongestLookAxis() {
        assertEquals(BlockFace.EAST, SandwormListener.lookFace(new Vector(1, 0.2, 0.3)));
        assertEquals(BlockFace.WEST, SandwormListener.lookFace(new Vector(-1, 0.2, 0.3)));
        assertEquals(BlockFace.SOUTH, SandwormListener.lookFace(new Vector(0.2, 0, 1)));
        assertEquals(BlockFace.NORTH, SandwormListener.lookFace(new Vector(0.2, 0, -1)));
        assertEquals(BlockFace.UP, SandwormListener.lookFace(new Vector(0.1, 1, 0.1)));
        assertEquals(BlockFace.DOWN, SandwormListener.lookFace(new Vector(0.1, -1, 0.1)));
    }
}
