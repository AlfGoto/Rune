package com.alfgoto.rune.gameplay.drops;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class BountifulGourdsListenerTest {

    @Test
    void fiftyPercentGivesAPumpkinAHalfChanceOfASecondOne() {
        assertEquals(1, BountifulGourdsListener.extra(1, 50, 0.49));
        assertEquals(0, BountifulGourdsListener.extra(1, 50, 0.5));
    }

    @Test
    void melonSlicesGetTheWholePartAndARolledRemainder() {
        assertEquals(3, BountifulGourdsListener.extra(6, 50, 0.99));
        assertEquals(2, BountifulGourdsListener.extra(5, 50, 0.6));
        assertEquals(3, BountifulGourdsListener.extra(5, 50, 0.4));
    }

    @Test
    void aHundredPercentDoublesAndZeroGivesNothing() {
        assertEquals(7, BountifulGourdsListener.extra(7, 100, 0.99));
        assertEquals(0, BountifulGourdsListener.extra(7, 0, 0));
    }
}
