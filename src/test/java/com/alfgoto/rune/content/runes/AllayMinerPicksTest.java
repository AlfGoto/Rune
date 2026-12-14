package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class AllayMinerPicksTest {

    @Test
    void takesTheNearestOne() {
        assertEquals(Optional.of(1), AllayMinerPicks.nearest(List.of(9, 4, 16, 1), d -> d));
    }

    @Test
    void takesNothingWhenThereIsNoCandidate() {
        assertEquals(Optional.empty(), AllayMinerPicks.nearest(List.<Integer>of(), d -> d));
    }

    @Test
    void rankNMinesOneOreEverySixMinusNSeconds() {
        for (int rank = 1; rank <= 5; rank++) {
            assertEquals(6 - rank, AllayMinerPicks.intervalSeconds(rank, 5, 1, 1), 1e-9);
        }
    }

    @Test
    void intervalNeverGoesBelowTheMinimum() {
        assertEquals(1, AllayMinerPicks.intervalSeconds(9, 5, 1, 1), 1e-9);
    }
}
