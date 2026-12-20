package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AllayMedicTest {

    @Test
    void healsOnlyWhenNotAtFullHealth() {
        assertTrue(AllayMedicModule.needsHealing(19.5, 20));
        assertFalse(AllayMedicModule.needsHealing(20, 20));
        assertFalse(AllayMedicModule.needsHealing(0, 20));
    }

    @Test
    void cooldownByRankIsFiveFourThreeTwoSeconds() {
        double[] expected = {5, 4, 3, 2};
        for (int rank = 1; rank <= 4; rank++) {
            assertEquals(expected[rank - 1], AllayTrips.intervalSeconds(rank, 5, 1, 2), 1e-9);
        }
    }
}
