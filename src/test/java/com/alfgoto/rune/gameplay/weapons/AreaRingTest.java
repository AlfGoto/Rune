package com.alfgoto.rune.gameplay.weapons;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class AreaRingTest {

    @Test
    void everyPointIsAtTheRadius() {
        double[][] points = AreaRing.points(3, 12, 0.4);
        assertEquals(12, points.length);
        for (double[] p : points) {
            assertEquals(3, Math.hypot(p[0], p[1]), 1e-9);
        }
    }

    @Test
    void zeroParticlesIsEmpty() {
        assertEquals(0, AreaRing.points(16, 0, 0).length);
    }
}
