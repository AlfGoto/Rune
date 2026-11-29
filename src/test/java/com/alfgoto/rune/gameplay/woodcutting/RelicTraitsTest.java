package com.alfgoto.rune.gameplay.woodcutting;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RelicTraitsTest {

    private static final double[] LOOK = {0, 0, 1};

    @Test
    void aMobInFrontIsLookedAt() {
        assertTrue(RelicTraits.looksAt(LOOK, new double[] {0, 0, 5}, 0.9));
        assertTrue(RelicTraits.looksAt(LOOK, new double[] {0.5, 0, 5}, 0.9));
    }

    @Test
    void aMobToTheSideOrBehindIsNot() {
        assertFalse(RelicTraits.looksAt(LOOK, new double[] {5, 0, 1}, 0.9));
        assertFalse(RelicTraits.looksAt(LOOK, new double[] {0, 0, -5}, 0.9));
    }

    @Test
    void theConeHoldsWhatIsAheadWithinRangeAndAngle() {
        assertTrue(RelicTraits.inCone(0, 1, 0, 10, 16, 30));
        assertTrue(RelicTraits.inCone(0, 1, 5, 10, 16, 30));
        assertTrue(RelicTraits.inCone(0, 1, 0, 0, 16, 30));
    }

    @Test
    void theConeLeavesOutWhatIsTooFarTooWideOrBehind() {
        assertFalse(RelicTraits.inCone(0, 1, 0, 17, 16, 30));
        assertFalse(RelicTraits.inCone(0, 1, 10, 5, 16, 30));
        assertFalse(RelicTraits.inCone(0, 1, 0, -5, 16, 30));
    }

    @Test
    void aMobOnTheSpotCountsAsLookedAt() {
        assertTrue(RelicTraits.looksAt(LOOK, new double[] {0, 0, 0}, 0.9));
    }
}
