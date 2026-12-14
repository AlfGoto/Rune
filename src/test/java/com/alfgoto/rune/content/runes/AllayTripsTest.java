package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class AllayTripsTest {

    @Test
    void takesTheNearestOne() {
        assertEquals(Optional.of(1), AllayTrips.nearest(List.of(9, 4, 16, 1), d -> d));
    }

    @Test
    void takesNothingWhenThereIsNoCandidate() {
        assertEquals(Optional.empty(), AllayTrips.nearest(List.<Integer>of(), d -> d));
    }

    @Test
    void rankNTakesOneTargetEverySixMinusNSeconds() {
        for (int rank = 1; rank <= 5; rank++) {
            assertEquals(6 - rank, AllayTrips.intervalSeconds(rank, 5, 1, 1), 1e-9);
        }
    }

    @Test
    void intervalNeverGoesBelowTheMinimum() {
        assertEquals(1, AllayTrips.intervalSeconds(9, 5, 1, 1), 1e-9);
    }
}
