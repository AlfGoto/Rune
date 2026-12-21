package com.alfgoto.rune.gameplay.weapons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

/** The beam bent by Homing (docs/jobs/combat-archery.md, "Homing"). */
class LaserPathTest {

    private static final Vector EYE = new Vector(0, 0, 0);
    private static final Vector AIM = new Vector(0, 0, 1);

    private static BoundingBox boxAround(Vector centre) {
        return BoundingBox.of(centre, 0.3, 0.9, 0.3);
    }

    @Test
    void noTargetMeansAStraightBeamOfTheFullRange() {
        List<Vector> path = LaserPath.of(EYE, AIM, null, 30);
        assertEquals(List.of(EYE, new Vector(0, 0, 30)), path);
    }

    @Test
    void theBeamBendsThroughTheTargetAndKeepsItsFullLength() {
        Vector target = new Vector(2, 0, 10);
        List<Vector> path = LaserPath.of(EYE, AIM, target, 30);
        assertEquals(30, LaserPath.length(path), 1e-6);
        assertTrue(path.stream().anyMatch(point -> point.distance(target) < 1e-9));
        // It leaves along the aim (less bent than the straight line to the target) and goes on past it.
        Vector first = path.get(1);
        assertTrue(first.getX() / first.getZ() < 0.1);
        Vector end = path.get(path.size() - 1);
        assertTrue(end.getZ() > 20 && end.getX() > 2);
        // It hits the target, which the straight beam misses.
        List<BoundingBox> boxes = List.of(boxAround(target));
        assertEquals(List.of(0), LaserShot.hitIndexes(path, boxes));
        assertTrue(LaserShot.hitIndexes(LaserPath.of(EYE, AIM, null, 30), boxes).isEmpty());
    }

    @Test
    void aMobCrossedByTwoSegmentsIsHitOnce() {
        Vector target = new Vector(1, 0, 6);
        List<Integer> hit = LaserShot.hitIndexes(LaserPath.of(EYE, AIM, target, 15), List.of(boxAround(target)));
        assertEquals(List.of(0), hit);
    }

    @Test
    void theBeamNeverGoesFurtherThanItsRange() {
        // The curve to a target at the very edge of the range is a bit longer than the range.
        List<Vector> path = LaserPath.of(EYE, AIM, new Vector(3, 0, 14.5), 15);
        assertEquals(15, LaserPath.length(path), 1e-6);
    }

    @Test
    void aBlockStopsTheBentBeam() {
        List<Vector> path = LaserPath.of(EYE, AIM, new Vector(2, 0, 10), 30);
        // A wall at z = 5.
        List<Vector> stopped = LaserPath.stopAtBlock(path, (from, to) -> to.getZ() < 5
                ? null
                : from.clone().add(to.clone().subtract(from).multiply((5 - from.getZ()) / (to.getZ() - from.getZ()))));
        assertEquals(5, stopped.get(stopped.size() - 1).getZ(), 1e-9);
        assertTrue(LaserPath.length(stopped) < 6);
    }
}
