package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.gameplay.weapons.WeaponCopy;
import org.junit.jupiter.api.Test;

class AllaySquireTest {

    @Test
    void hitsAtTheWeaponsAttackSpeed() {
        // 1.6 hits per second: 8 hits in 5 s (100 ticks), each one sent and done.
        double charge = 0;
        int hits = 0;
        for (int tick = 0; tick < 100; tick++) {
            WeaponCopy.Step step = WeaponCopy.advance(charge, 1.6);
            hits += step.actions();
            charge = AllaySquireModule.next(step, step.actions() > 0);
        }
        assertEquals(8, hits);
    }

    @Test
    void aFullBarWaitsWhenThereIsNoMobOrTheAllayIsAway() {
        WeaponCopy.Step step = WeaponCopy.advance(1, 1.6);
        assertEquals(1, step.actions());
        assertEquals(1.0, AllaySquireModule.next(step, false), 1e-9);
    }

    @Test
    void aBarStillFillingKeepsItsCharge() {
        WeaponCopy.Step step = WeaponCopy.advance(0.2, 1.6);
        assertEquals(0, step.actions());
        assertEquals(0.28, AllaySquireModule.next(step, false), 1e-9);
    }
}
