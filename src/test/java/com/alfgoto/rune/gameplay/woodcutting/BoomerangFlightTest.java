package com.alfgoto.rune.gameplay.woodcutting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

class BoomerangFlightTest {

    private static final Vector PLAYER = new Vector(0, 0, 0);

    /** Mobs on the x axis: a mob is near a point when it is within 1 block. */
    private static Function<Vector, Collection<String>> mobs(Map<String, Double> at) {
        return point -> {
            List<String> near = new ArrayList<>();
            at.forEach((name, x) -> {
                if (Math.abs(point.getX() - x) <= 1) {
                    near.add(name);
                }
            });
            return near;
        };
    }

    private static BoomerangFlight<String> flight(double range) {
        return new BoomerangFlight<>(PLAYER.clone(), new Vector(1, 0, 0), range, 1, 1);
    }

    @Test
    void tripOutEndsAtTheFirstMobAndOnlyItIsHitOut() {
        var flight = flight(20);
        var near = mobs(Map.of("first", 5.0, "second", 5.5));
        List<String> outHits = new ArrayList<>();
        while (!flight.isReturning()) {
            outHits.addAll(flight.step(PLAYER, near, p -> false).hits());
        }
        assertEquals(1, outHits.size());
    }

    @Test
    void wayBackHitsEveryMobPassedThroughOnceEach() {
        var flight = flight(20);
        var out = mobs(Map.of("first", 5.0));
        while (!flight.isReturning()) {
            flight.step(PLAYER, out, p -> false);
        }
        // A mob walked onto the way back.
        var near = mobs(Map.of("walker", 1.0, "other", 2.5));
        List<String> back = new ArrayList<>();
        boolean done = false;
        for (int i = 0; i < 50 && !done; i++) {
            var step = flight.step(PLAYER, near, p -> false);
            back.addAll(step.hits());
            done = step.done();
        }
        assertTrue(done);
        assertEquals(2, back.size());
        assertTrue(back.containsAll(List.of("walker", "other")));
    }

    @Test
    void noMobMeansItTurnsBackAtTheRangeWithNoHit() {
        var flight = flight(6);
        int steps = 0;
        while (!flight.isReturning()) {
            assertTrue(flight.step(PLAYER, mobs(Map.of()), p -> false).hits().isEmpty());
            steps++;
        }
        assertEquals(6, steps);
    }

    @Test
    void aSolidBlockTurnsItBack() {
        var flight = flight(20);
        int steps = 0;
        while (!flight.isReturning()) {
            flight.step(PLAYER, mobs(Map.of()), p -> p.getX() >= 4);
            steps++;
        }
        assertTrue(steps < 6);
        assertFalse(flight.step(PLAYER, mobs(Map.of()), p -> false).done());
    }
}
