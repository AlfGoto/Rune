package com.alfgoto.rune.gameplay.danger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.gameplay.danger.DangerLevel.Breakdown;
import com.alfgoto.rune.gameplay.danger.DangerLevel.Dimension;
import org.junit.jupiter.api.Test;

class DangerLevelTest {

    private static final DangerSettings S = new DangerSettings(200, 1.0, 4.0, 1.0, 5, 0, 20, 50, 20);

    @Test
    void distanceGrowsWithBlocksFromSpawn() {
        assertEquals(20, DangerLevel.compute(S, Dimension.OVERWORLD, 0, false, 15).total());
        assertEquals(25, DangerLevel.compute(S, Dimension.OVERWORLD, 1000, false, 15).total());
    }

    @Test
    void netherIsSteeperThanOverworld() {
        assertEquals(70, DangerLevel.compute(S, Dimension.NETHER, 1000, false, 15).total());
    }

    @Test
    void endIsTheSameAsOverworld() {
        assertEquals(
                DangerLevel.compute(S, Dimension.OVERWORLD, 1000, false, 15).total(),
                DangerLevel.compute(S, Dimension.END, 1000, false, 15).total());
    }

    @Test
    void nightAddsBonusInOverworld() {
        Breakdown b = DangerLevel.compute(S, Dimension.OVERWORLD, 1000, true, 15);
        assertTrue(b.night());
        assertEquals(30, b.total());
    }

    @Test
    void nightNeverCountsInNetherOrEnd() {
        assertFalse(DangerLevel.compute(S, Dimension.NETHER, 1000, true, 15).night());
        assertEquals(70, DangerLevel.compute(S, Dimension.NETHER, 1000, true, 15).total());
        assertEquals(25, DangerLevel.compute(S, Dimension.END, 1000, true, 15).total());
    }

    @Test
    void undergroundOnlyCountsForAnOverworldNight() {
        assertFalse(DangerLevel.compute(S, Dimension.NETHER, 1000, true, 0).underground());
        assertFalse(DangerLevel.compute(S, Dimension.NETHER, 1000, false, 0).underground());
        assertFalse(DangerLevel.compute(S, Dimension.OVERWORLD, 1000, false, 0).underground());
    }

    @Test
    void nightDoesNotCountUnderground() {
        Breakdown b = DangerLevel.compute(S, Dimension.OVERWORLD, 1000, true, 0);
        assertTrue(b.underground());
        assertFalse(b.night());
        assertEquals(25, b.total());
    }

    @Test
    void baseAtSpawn() {
        assertEquals(20, DangerLevel.compute(S, Dimension.OVERWORLD, 0, false, 15).total());
        assertEquals(20, DangerLevel.compute(S, Dimension.OVERWORLD, 0, false, 0).total());
        assertEquals(50, DangerLevel.compute(S, Dimension.NETHER, 0, false, 15).total());
        assertEquals(20, DangerLevel.compute(S, Dimension.END, 0, false, 15).total());
    }

    @Test
    void netherIsAtLeastTwiceTheOverworldNightEverywhere() {
        for (double distance = 0; distance <= 5000; distance += 100) {
            double overworldNight = DangerLevel.compute(S, Dimension.OVERWORLD, distance, true, 15).total();
            double nether = DangerLevel.compute(S, Dimension.NETHER, distance, false, 15).total();
            assertTrue(nether >= 2 * overworldNight, "distance " + distance);
        }
    }
}
