package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FeralAllayRulesTest {

    @Test
    void otherAllayRunesAreFasterByRank() {
        assertEquals(1, FeralAllayRules.speedFactor(0, 2, 1));
        assertEquals(2, FeralAllayRules.speedFactor(1, 2, 1));
        assertEquals(3, FeralAllayRules.speedFactor(2, 2, 1));
        assertEquals(4, FeralAllayRules.speedFactor(3, 2, 1));
    }

    @Test
    void biteOnPlayerIsOneTwoThreeHearts() {
        assertEquals(2, FeralAllayRules.biteOnPlayer(1, 1, 1));
        assertEquals(4, FeralAllayRules.biteOnPlayer(2, 1, 1));
        assertEquals(6, FeralAllayRules.biteOnPlayer(3, 1, 1));
    }

    @Test
    void biteNeverKills() {
        assertEquals(6, FeralAllayRules.neverDeadly(6, 20));
        assertEquals(2, FeralAllayRules.neverDeadly(6, 3));
        assertEquals(0, FeralAllayRules.neverDeadly(6, 1));
        assertEquals(0, FeralAllayRules.neverDeadly(6, 0.5));
    }

    @Test
    void fivePercentChance() {
        assertTrue(FeralAllayRules.bites(0.04, 0.05));
        assertFalse(FeralAllayRules.bites(0.05, 0.05));
        assertFalse(FeralAllayRules.bites(0.9, 0.05));
    }
}
