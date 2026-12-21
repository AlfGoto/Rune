package com.alfgoto.rune.gameplay.weapons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.gameplay.effects.Stacking;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class InfinityTest {

    private static List<Stacking.Source> rank(int rank) {
        return List.of(new Stacking.Source("infinity", rank * 25.0));
    }

    @Test
    void rankNGivesNTimes25Percent() {
        for (int rank = 1; rank <= 4; rank++) {
            assertEquals(rank * 0.25, Infinity.chance(rank(rank)), 1e-9);
        }
    }

    @Test
    void chanceStacksAndIsClampedTo100() {
        List<Stacking.Source> both = List.of(
                new Stacking.Source("infinity", 100.0), new Stacking.Source("infinity", 55.0));
        assertEquals(1.0, Infinity.chance(both), 1e-9);
    }

    @Test
    void rankFourNeverUsesAnArrow() {
        Random random = new Random(1);
        for (int i = 0; i < 1000; i++) {
            assertTrue(Infinity.saved(rank(4), random));
        }
    }

    @Test
    void noInfinityAlwaysUsesTheArrow() {
        Random random = new Random(1);
        for (int i = 0; i < 1000; i++) {
            assertFalse(Infinity.saved(List.of(new Stacking.Source("damage", 40)), random));
            assertFalse(Infinity.saved(List.of(), random));
        }
    }

    @Test
    void rankTwoSavesAboutHalf() {
        Random random = new Random(7);
        int saved = 0;
        for (int i = 0; i < 10_000; i++) {
            if (Infinity.saved(rank(2), random)) {
                saved++;
            }
        }
        assertEquals(5000, saved, 300);
    }
}
