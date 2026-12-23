package com.alfgoto.rune.gameplay.weapons;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.gameplay.effects.Stacking;
import java.util.List;
import org.junit.jupiter.api.Test;

class WeaponCopyTest {

    private static WeaponCopy copy(double damage, double speed, Stacking.Source... sources) {
        // The weapon item is only shown by a display: the maths never reads it.
        return new WeaponCopy(null, true, damage, speed, List.of(sources));
    }

    @Test
    void theCopyCarriesTheDamagePercentOfTheWeapon() {
        var copy = copy(10, 1.6, new Stacking.Source("damage", 100), new Stacking.Source("damage", 100));
        assertEquals(40, copy.hitDamage(), 1e-9);
    }

    @Test
    void theCopyCarriesTheAttackSpeedOfTheWeapon() {
        assertEquals(1.6, copy(6, 1.6).perSecond(), 1e-9);
        assertEquals(2.24, copy(6, 1.6, new Stacking.Source("attack_speed", 40)).perSecond(), 1e-9);
    }

    @Test
    void theMultiplierSlowsTheClock() {
        assertEquals(0.8, copy(6, 1.6).perSecond(0.5), 1e-9);
        assertEquals(0, copy(6, 1.6).perSecond(-1), 1e-9);
    }

    @Test
    void theClockHitsAtTheAttackSpeed() {
        double charge = 0;
        int hits = 0;
        for (int tick = 0; tick < 100; tick++) { // 5 seconds
            var step = WeaponCopy.advance(charge, 1.6);
            hits += step.actions();
            charge = step.charge();
        }
        assertEquals(8, hits);
    }

    @Test
    void aReadyClockHitsOnTheFirstTick() {
        assertEquals(1, WeaponCopy.advance(1, 1.6).actions());
    }

    @Test
    void aFastWeaponCanHitTwiceInOneTick() {
        assertEquals(2, WeaponCopy.advance(0, 40).actions());
    }

    @Test
    void theCopyKeepsItsOwnEffectsWhateverThePlayerHoldsNow() {
        // The copy reads only its own sources (Wither included), never the held item.
        var copy = copy(6, 1.6, new Stacking.Source("wither", 30));
        assertEquals(30, Stacking.total("wither", copy.sources()), 1e-9);
        assertEquals(0, Stacking.total("wither", List.of()), 1e-9);
    }

    @Test
    void noCopyIsHittingOutsideAHit() {
        assertEquals(null, new WeaponCopies(null, null, null, null).hittingCopy());
        assertEquals(false, new WeaponCopies(null, null, null, null).isCopyHit());
    }
}
