package com.alfgoto.rune.gameplay.weapons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.gameplay.effects.Stacking;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SwordArrowTest {

    private static Stacking.Source source(String id, double value) {
        return new Stacking.Source(id, value);
    }

    @Test
    void theHotbarIsSearchedBeforeTheRestOfTheInventory() {
        assertEquals(3, SwordArrow.pickSlot(Set.of(3, 12)::contains).getAsInt());
        assertEquals(12, SwordArrow.pickSlot(Set.of(12, 20)::contains).getAsInt());
        assertTrue(SwordArrow.pickSlot(slot -> false).isEmpty());
    }

    @Test
    void theHitUsesTheSwordEffectsTimesTheBowDamagePercent() {
        // Sword 6 damage with Damage +100%; bow with Damage +50%.
        var sword = new WeaponCopy(null, true, 6, 1.6, List.of(source("damage", 100)));
        var shot = SwordArrow.shotCopy(sword, List.of(source("damage", 50)), 1.0);
        assertEquals(6 * 1.5 * 2.0, shot.hitDamage(), 1e-9);
        assertEquals(sword.sources(), shot.sources());
    }

    @Test
    void aPartialDrawHitsForAShare() {
        var sword = new WeaponCopy(null, true, 6, 1.6, List.of());
        assertEquals(3, SwordArrow.shotCopy(sword, List.of(), 0.5).hitDamage(), 1e-9);
    }

    @Test
    void infinityAtOneHundredPercentKeepsTheSwordEveryTime() {
        var bow = List.of(source("infinity", 100), source("infinity", 55));
        Random random = new Random(1);
        for (int i = 0; i < 1000; i++) {
            assertTrue(SwordArrow.keeps(bow, random));
        }
    }

    @Test
    void noInfinityNeverKeepsTheSword() {
        Random random = new Random(1);
        for (int i = 0; i < 1000; i++) {
            assertFalse(SwordArrow.keeps(List.of(), random));
        }
    }

    @Test
    void onlyTheRuneCountsAsSwordArrow() {
        assertTrue(SwordArrow.has(List.of(source("sword_arrow", 1))));
        assertFalse(SwordArrow.has(List.of(source("damage", 20))));
    }
}
