package com.alfgoto.rune.gameplay.weapons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class WitherWoundsTest {

    private static double tickOnce(WitherWounds<String> wounds, String mob) {
        Map<String, Double> out = new HashMap<>();
        wounds.tick(out::put);
        return out.getOrDefault(mob, 0.0);
    }

    @Test
    void oneHitDealsHalfOfItOverTenSeconds() {
        WitherWounds<String> wounds = new WitherWounds<>();
        wounds.add("zombie", 10 * 0.5, 10);
        double total = 0;
        for (int second = 0; second < 10; second++) {
            double dealt = tickOnce(wounds, "zombie");
            assertEquals(0.5, dealt, 1e-9);
            total += dealt;
        }
        assertEquals(5, total, 1e-9);
        assertEquals(0, tickOnce(wounds, "zombie"), 1e-9);
        assertTrue(wounds.isEmpty());
    }

    @Test
    void everyHitAddsItsOwnWound() {
        WitherWounds<String> wounds = new WitherWounds<>();
        wounds.add("zombie", 5, 10);
        wounds.add("zombie", 5, 10);
        wounds.add("zombie", 10, 10);
        assertEquals(2.0, wounds.perSecond("zombie"), 1e-9);
        assertEquals(2.0, tickOnce(wounds, "zombie"), 1e-9);
    }

    @Test
    void aLaterHitKeepsItsOwnClock() {
        WitherWounds<String> wounds = new WitherWounds<>();
        wounds.add("zombie", 10, 10);
        for (int second = 0; second < 5; second++) {
            tickOnce(wounds, "zombie");
        }
        wounds.add("zombie", 10, 10);
        assertEquals(2.0, tickOnce(wounds, "zombie"), 1e-9);
        for (int second = 0; second < 4; second++) {
            tickOnce(wounds, "zombie");
        }
        // the first wound is over, the second one has 5 seconds left
        assertEquals(1.0, tickOnce(wounds, "zombie"), 1e-9);
        assertEquals(1.0, wounds.perSecond("zombie"), 1e-9);
    }

    @Test
    void oneLoopHandlesEveryMob() {
        WitherWounds<String> wounds = new WitherWounds<>();
        wounds.add("a", 10, 10);
        wounds.add("b", 20, 10);
        Map<String, Double> out = new HashMap<>();
        wounds.tick(out::put);
        assertEquals(1.0, out.get("a"), 1e-9);
        assertEquals(2.0, out.get("b"), 1e-9);
        assertEquals(2, wounds.mobCount());
    }

    @Test
    void nothingToAddWithNoDamageOrNoTime() {
        WitherWounds<String> wounds = new WitherWounds<>();
        wounds.add("zombie", 0, 10);
        wounds.add("zombie", 5, 0);
        assertTrue(wounds.isEmpty());
    }

    @Test
    void aRemovedMobIsForgotten() {
        WitherWounds<String> wounds = new WitherWounds<>();
        wounds.add("zombie", 5, 10);
        wounds.remove("zombie");
        assertTrue(wounds.isEmpty());
    }
}
