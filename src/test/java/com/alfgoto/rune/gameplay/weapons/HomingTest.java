package com.alfgoto.rune.gameplay.weapons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

class HomingTest {

    private static final Vector ORIGIN = new Vector(0, 0, 0);
    private static final Vector FORWARD = new Vector(0, 0, 1);

    private static String pick(Map<String, Vector> mobs, Set<String> hidden, List<String> claimed) {
        return Homing.pick(ORIGIN, FORWARD, mobs.keySet(), mobs::get, 30, 32, m -> !hidden.contains(m), claimed);
    }

    @Test
    void picksTheMobClosestToTheFlightLineNotTheNearest() {
        Map<String, Vector> mobs = Map.of(
                "near_but_off", new Vector(2, 0, 5),
                "far_but_on_line", new Vector(0.3, 0, 20));
        assertEquals("far_but_on_line", pick(mobs, Set.of(), List.of()));
    }

    @Test
    void ignoresMobsOutsideTheCone() {
        // 20 degrees off the line: outside a 30 degree cone (15 degrees each side).
        double x = 10 * Math.tan(Math.toRadians(20));
        assertNull(pick(Map.of("side", new Vector(x, 0, 10)), Set.of(), List.of()));
        double inside = 10 * Math.tan(Math.toRadians(10));
        assertEquals("side", pick(Map.of("side", new Vector(inside, 0, 10)), Set.of(), List.of()));
    }

    @Test
    void ignoresMobsBehindTheArrow() {
        assertNull(pick(Map.of("behind", new Vector(0, 0, -5)), Set.of(), List.of()));
    }

    @Test
    void ignoresMobsBeyondTheRange() {
        assertNull(pick(Map.of("far", new Vector(0, 0, 40)), Set.of(), List.of()));
        assertEquals("edge", pick(Map.of("edge", new Vector(0, 0, 32)), Set.of(), List.of()));
    }

    @Test
    void ignoresMobsWithoutLineOfSight() {
        Map<String, Vector> mobs = Map.of("wall", new Vector(0, 0, 5), "open", new Vector(1, 0, 10));
        assertEquals("open", pick(mobs, Set.of("wall"), List.of()));
        assertNull(pick(Map.of("wall", new Vector(0, 0, 5)), Set.of("wall"), List.of()));
    }

    @Test
    void multishotArrowsTakeDifferentMobsWhenThereAreEnough() {
        Map<String, Vector> mobs = Map.of("a", new Vector(0, 0, 10), "b", new Vector(1, 0, 10));
        assertEquals("a", pick(mobs, Set.of(), List.of()));
        assertEquals("b", pick(mobs, Set.of(), List.of("a")));
    }

    @Test
    void whenNotEnoughMobsTheyShareOne() {
        assertEquals("a", pick(Map.of("a", new Vector(0, 0, 10)), Set.of(), List.of("a")));
    }

    @Test
    void noMobMeansNoTargetSoTheArrowFliesStraight() {
        assertNull(pick(Map.of(), Set.of(), List.of()));
    }

    @Test
    void steeringKeepsTheSpeedAndTurnsByAtMostTheLimit() {
        Vector velocity = new Vector(0, 0, 3);
        Vector turned = Homing.steer(velocity, ORIGIN, new Vector(10, 0, 0), 6);
        assertEquals(3, turned.length(), 1e-9);
        assertEquals(6, Math.toDegrees(velocity.angle(turned)), 1e-6);
        assertTrue(turned.getX() > 0);
    }

    @Test
    void steeringSnapsWhenTheTargetIsWithinTheLimit() {
        Vector turned = Homing.steer(new Vector(0, 0, 3), ORIGIN, new Vector(0.1, 0, 10), 6);
        Vector expected = new Vector(0.1, 0, 10).normalize().multiply(3);
        assertEquals(0, turned.distance(expected), 1e-9);
    }
}
