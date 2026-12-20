package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class BladeOrbitTest {

    @Test
    void rankNIsNSwordsEvenlySpaced() {
        for (int count = 1; count <= BladeOrbitModule.MAX_RANK; count++) {
            double step = 2 * Math.PI / count;
            for (int i = 0; i < count; i++) {
                assertEquals(i * step, BladeOrbitModule.swordOffset(i, count), 1e-9);
            }
            // The last sword is one step before the first one: the gaps are all equal.
            assertEquals(2 * Math.PI, BladeOrbitModule.swordOffset(count - 1, count) + step, 1e-9);
        }
    }

    @Test
    void maxRankIsEight() {
        assertEquals(8, BladeOrbitModule.MAX_RANK);
    }

    @Test
    void aSwordHitsAMobOnlyOncePerInterval() {
        var gate = new BladeOrbitModule.HitGate();
        UUID owner = UUID.randomUUID();
        UUID mob = UUID.randomUUID();
        assertTrue(gate.tryHit(0, owner, mob, 100, 10));
        assertFalse(gate.tryHit(0, owner, mob, 105, 10));
        assertFalse(gate.tryHit(0, owner, mob, 109, 10));
        assertTrue(gate.tryHit(0, owner, mob, 110, 10));
    }

    @Test
    void eachSwordAndEachMobHasItsOwnLimit() {
        var gate = new BladeOrbitModule.HitGate();
        UUID owner = UUID.randomUUID();
        UUID zombie = UUID.randomUUID();
        UUID skeleton = UUID.randomUUID();
        assertTrue(gate.tryHit(0, owner, zombie, 100, 10));
        assertTrue(gate.tryHit(1, owner, zombie, 100, 10));
        assertTrue(gate.tryHit(0, owner, skeleton, 100, 10));
        assertFalse(gate.tryHit(1, owner, zombie, 101, 10));
    }

    @Test
    void pruneForgetsFinishedIntervals() {
        var gate = new BladeOrbitModule.HitGate();
        UUID owner = UUID.randomUUID();
        UUID mob = UUID.randomUUID();
        gate.tryHit(0, owner, mob, 100, 10);
        gate.prune(105, 10);
        assertFalse(gate.tryHit(0, owner, mob, 105, 10));
        gate.prune(110, 10);
        assertTrue(gate.tryHit(0, owner, mob, 110, 10));
    }
}
