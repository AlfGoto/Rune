package com.alfgoto.rune.gameplay.weapons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.gameplay.effects.Stacking;
import java.util.List;
import java.util.UUID;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

class BladeOrbitsTest {

    @Test
    void rankNIsNSwordsEvenlySpaced() {
        for (int count = 1; count <= BladeOrbits.MAX_RANK; count++) {
            double step = 2 * Math.PI / count;
            for (int i = 0; i < count; i++) {
                assertEquals(i * step, BladeOrbits.swordOffset(i, count), 1e-9);
            }
            // The last sword is one step before the first one: the gaps are all equal.
            assertEquals(2 * Math.PI, BladeOrbits.swordOffset(count - 1, count) + step, 1e-9);
        }
    }

    @Test
    void maxRankIsEight() {
        assertEquals(8, BladeOrbits.MAX_RANK);
    }

    @Test
    void aWeaponCopyCarriesItsOwnRankAsTheSwordCount() {
        assertEquals(3, BladeOrbits.countOf(copyWith(3)));
        assertEquals(0, BladeOrbits.countOf(copyWith(0)));
    }

    @Test
    void theSwordCountNeverPassesTheMaxRank() {
        assertEquals(BladeOrbits.MAX_RANK, BladeOrbits.countOf(copyWith(20)));
    }

    @Test
    void eachCarrierHasItsOwnOrbitKey() {
        UUID owner = UUID.randomUUID();
        assertNotEquals(owner, BladeOrbits.key(owner, "allay_squire"));
        assertNotEquals(BladeOrbits.key(owner, "allay_squire"), BladeOrbits.key(owner, "turret"));
        assertEquals(BladeOrbits.key(owner, "turret"), BladeOrbits.key(owner, "turret"));
    }

    @Test
    void theSameSwordAndMobHaveSeparateLimitsOnTwoCarriers() {
        var gate = new BladeOrbits.HitGate();
        UUID player = UUID.randomUUID();
        UUID turret = UUID.randomUUID();
        UUID mob = UUID.randomUUID();
        assertTrue(gate.tryHit(0, player, mob, 100, 10));
        assertTrue(gate.tryHit(0, turret, mob, 100, 10));
        assertFalse(gate.tryHit(0, turret, mob, 101, 10));
    }

    @Test
    void aSwordHitsAMobOnlyOncePerInterval() {
        var gate = new BladeOrbits.HitGate();
        UUID owner = UUID.randomUUID();
        UUID mob = UUID.randomUUID();
        assertTrue(gate.tryHit(0, owner, mob, 100, 10));
        assertFalse(gate.tryHit(0, owner, mob, 105, 10));
        assertFalse(gate.tryHit(0, owner, mob, 109, 10));
        assertTrue(gate.tryHit(0, owner, mob, 110, 10));
    }

    @Test
    void eachSwordAndEachMobHasItsOwnLimit() {
        var gate = new BladeOrbits.HitGate();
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
        var gate = new BladeOrbits.HitGate();
        UUID owner = UUID.randomUUID();
        UUID mob = UUID.randomUUID();
        gate.tryHit(0, owner, mob, 100, 10);
        gate.prune(105, 10);
        assertFalse(gate.tryHit(0, owner, mob, 105, 10));
        gate.prune(110, 10);
        assertTrue(gate.tryHit(0, owner, mob, 110, 10));
    }

    private static WeaponCopy copyWith(double rank) {
        var source = new Stacking.Source(BladeOrbits.EFFECT, rank);
        return new WeaponCopy((ItemStack) null, true, 7, 1.6, List.of(source));
    }
}
