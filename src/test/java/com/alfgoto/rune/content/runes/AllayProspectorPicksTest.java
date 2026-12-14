package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class AllayProspectorPicksTest {

    @Test
    void rangeGrowsWithTheRank() {
        assertEquals(8, AllayProspectorPicks.radius(1, 8, 4));
        assertEquals(12, AllayProspectorPicks.radius(2, 8, 4));
        assertEquals(16, AllayProspectorPicks.radius(3, 8, 4));
    }

    @Test
    void keepsTheNearestOresFirst() {
        assertEquals(List.of(1, 4), AllayProspectorPicks.nearest(List.of(9, 4, 16, 1), 2, d -> d));
    }

    @Test
    void takesNothingWhenThereIsNoOre() {
        assertEquals(List.of(), AllayProspectorPicks.nearest(List.<Integer>of(), 5, d -> d));
    }
}
