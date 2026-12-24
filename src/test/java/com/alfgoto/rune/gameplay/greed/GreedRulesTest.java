package com.alfgoto.rune.gameplay.greed;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The numbers of Greed: no server needed. */
class GreedRulesTest {

    private final GreedRules rules = new GreedRules(2, 1, 5, 5, 1);

    @Test
    void dropsAreX2X3X4ByRank() {
        assertEquals(1, rules.dropFactor(0));
        assertEquals(2, rules.dropFactor(1));
        assertEquals(3, rules.dropFactor(2));
        assertEquals(4, rules.dropFactor(3));
        assertEquals(12, rules.multiply(3, 3));
    }

    @Test
    void wearIsX5X10X15ByRank() {
        assertEquals(1, rules.wearFactor(0));
        assertEquals(5, rules.wearFactor(1));
        assertEquals(10, rules.wearFactor(2));
        assertEquals(15, rules.wearFactor(3));
    }

    @Test
    void wearMultipliesWhatUnbreakingLeft() {
        assertEquals(0, rules.wear(0, 3));
        assertEquals(30, rules.wear(2, 3));
        assertEquals(2, rules.wear(2, 0));
    }

    @Test
    void aRodGetsOneExtraCatchPerRank() {
        assertEquals(0, rules.extraCatches(0));
        assertEquals(1, rules.extraCatches(1));
        assertEquals(3, rules.extraCatches(3));
    }
}
