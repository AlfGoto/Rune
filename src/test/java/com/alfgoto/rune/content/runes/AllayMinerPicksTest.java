package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class AllayMinerPicksTest {

    @Test
    void takesTheNearestXFirst() {
        assertEquals(List.of(1, 4), AllayMinerPicks.nearest(List.of(9, 4, 16, 1), d -> d, 2));
    }

    @Test
    void takesAllWhenThereAreFewerThanX() {
        assertEquals(List.of(2, 3), AllayMinerPicks.nearest(List.of(3, 2), d -> d, 5));
    }

    @Test
    void takesNothingForZero() {
        assertEquals(List.of(), AllayMinerPicks.nearest(List.of(3, 2), d -> d, 0));
    }
}
