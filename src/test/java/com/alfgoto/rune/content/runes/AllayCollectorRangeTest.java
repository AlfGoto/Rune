package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AllayCollectorRangeTest {

    @Test
    void insideRadiusCollects() {
        assertTrue(AllayCollectorRange.within(3, 4, 0, 5));
        assertTrue(AllayCollectorRange.within(0, 0, 0, 1));
    }

    @Test
    void outsideRadiusDoesNot() {
        assertFalse(AllayCollectorRange.within(3, 4, 1, 5));
    }

    @Test
    void noRankCollectsNothing() {
        assertFalse(AllayCollectorRange.within(0, 0, 0, 0));
    }
}
