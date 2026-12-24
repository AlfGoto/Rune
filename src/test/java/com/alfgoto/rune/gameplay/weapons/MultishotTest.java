package com.alfgoto.rune.gameplay.weapons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.gameplay.effects.Stacking;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

class MultishotTest {

    /** Level, looking south: x is the width of the cone, y its height. */
    private static final Vector SOUTH = new Vector(0, 0, 1);

    @Test
    void rankNGivesNExtraShots() {
        for (int rank = 1; rank <= 6; rank++) {
            assertEquals(rank, Multishot.extra(List.of(new Stacking.Source("multishot", rank))));
        }
    }

    @Test
    void noMultishotMeansNoExtraShot() {
        assertEquals(0, Multishot.extra(List.of(new Stacking.Source("damage", 40))));
        assertEquals(0, Multishot.extra(List.of()));
        assertTrue(Multishot.cone(SOUTH, 0, 0, 0).isEmpty());
    }

    @Test
    void theConeIsAsWideAsTheOldFlatFan() {
        for (int count = 1; count <= 20; count++) {
            assertEquals(
                    Math.abs(Multishot.yawOffset(count - 1, 2.4)), Multishot.coneDegrees(count, 2.4, 2), 1e-9);
        }
    }

    @Test
    void theSpiralStaysRoundAtAnyAimAndNeverTouchesTheBaseShot() {
        for (Vector aim : List.of(SOUTH, new Vector(2, 3, -1), new Vector(0, -1, 0))) {
            Vector before = aim.clone();
            List<Vector> shots = Multishot.cone(aim, 20, 24, 77);
            assertEquals(20, shots.size());
            for (int i = 0; i < shots.size(); i++) {
                assertEquals(24 * Math.sqrt((i + 1) / 20.0), degrees(aim, shots.get(i)), 1e-2, aim + " #" + i);
                assertEquals(aim.length(), shots.get(i).length(), 1e-9);
            }
            assertEquals(before, aim, "the aim is not changed");
        }
    }

    @Test
    void theConeIsFilledWithNoHoleAndNoPile() {
        for (int count = 1; count <= 20; count++) {
            double radius = 10;
            double spacing = radius / Math.sqrt(count);
            // The base shot, in the middle, then the extra ones.
            List<Vector> shots = new ArrayList<>(List.of(SOUTH));
            shots.addAll(Multishot.cone(SOUTH, count, radius, 0));
            for (int i = 0; i < shots.size(); i++) {
                for (int j = i + 1; j < shots.size(); j++) {
                    assertTrue(degrees(shots.get(i), shots.get(j)) > 0.7 * spacing, count + ": a pile");
                }
            }
            for (int off = 0; off <= 10; off++) {
                for (int around = 0; around < 360; around += 15) {
                    Vector spot = spot(off, around);
                    double nearest = shots.stream().mapToDouble(s -> degrees(s, spot)).min().orElseThrow();
                    assertTrue(nearest < 2 * spacing, count + ": a hole at " + off + " / " + around);
                }
            }
        }
    }

    @Test
    void oneVolleyGoesAsFarUpAndDownAsLeftAndRight() {
        for (int turn = 0; turn < 360; turn += 30) {
            List<Vector> shots = Multishot.cone(SOUTH, 20, 24, turn);
            double edge = 0.6 * Math.sin(Math.toRadians(24));
            assertTrue(shots.stream().anyMatch(s -> s.getX() > edge), "one side");
            assertTrue(shots.stream().anyMatch(s -> s.getX() < -edge), "the other side");
            assertTrue(shots.stream().anyMatch(s -> s.getY() > edge), "up");
            assertTrue(shots.stream().anyMatch(s -> s.getY() < -edge), "down");
            double width = shots.stream().mapToDouble(s -> s.getX() * s.getX()).sum();
            double height = shots.stream().mapToDouble(s -> s.getY() * s.getY()).sum();
            assertEquals(1, height / width, 0.3, "turn " + turn);
        }
    }

    @Test
    void oneExtraShotGoesEveryWayOverManyVolleys() {
        double width = 0;
        double height = 0;
        for (int turn = 0; turn < 360; turn++) {
            Vector shot = Multishot.cone(SOUTH, 1, 2.4, turn).getFirst();
            width += shot.getX() * shot.getX();
            height += shot.getY() * shot.getY();
        }
        assertEquals(width, height, 1e-9);
    }

    @Test
    void anotherTurnMakesAnotherVolley() {
        assertNotEquals(Multishot.cone(SOUTH, 5, 6, 10), Multishot.cone(SOUTH, 5, 6, 50));
    }

    private static double degrees(Vector a, Vector b) {
        return Math.toDegrees(a.angle(b));
    }

    /** The direction {@code off} degrees from {@link #SOUTH}, {@code around} degrees around it. */
    private static Vector spot(double off, double around) {
        double side = Math.sin(Math.toRadians(off));
        return new Vector(
                side * Math.cos(Math.toRadians(around)),
                side * Math.sin(Math.toRadians(around)),
                Math.cos(Math.toRadians(off)));
    }
}
