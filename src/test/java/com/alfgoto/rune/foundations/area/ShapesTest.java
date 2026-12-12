package com.alfgoto.rune.foundations.area;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.foundations.area.Shapes.Offset;
import java.util.List;
import org.junit.jupiter.api.Test;

class ShapesTest {

    @Test
    void squareIsFlatAndSizedBySide() {
        List<Offset> square = Shapes.square(1, Shapes.NO_CAP);
        assertEquals(9, square.size());
        assertTrue(square.stream().allMatch(o -> o.y() == 0));
        assertEquals(25, Shapes.square(2, Shapes.NO_CAP).size());
    }

    @Test
    void discIsFlatAndRound() {
        List<Offset> disc = Shapes.disc(2, Shapes.NO_CAP);
        assertEquals(13, disc.size());
        assertTrue(disc.stream().allMatch(o -> o.y() == 0));
        assertFalse(disc.contains(new Offset(2, 0, 2)));
        assertTrue(disc.contains(new Offset(2, 0, 0)));
    }

    @Test
    void boxIsSizedBySidesAndHeights() {
        List<Offset> box = Shapes.box(1, 1, 3, 2, Shapes.NO_CAP);
        assertEquals(3 * 5 * 5, box.size());
        assertTrue(box.contains(new Offset(1, -1, 2)));
        assertTrue(box.contains(new Offset(-1, 3, -2)));
        assertFalse(box.contains(new Offset(0, -2, 0)));
        assertFalse(box.contains(new Offset(0, 4, 0)));
    }

    @Test
    void cylinderIsADiscStackedUpAndDown() {
        List<Offset> cylinder = Shapes.cylinder(2, 1, Shapes.NO_CAP);
        assertEquals(13 * 3, cylinder.size());
        assertTrue(cylinder.contains(new Offset(2, 1, 0)));
        assertFalse(cylinder.contains(new Offset(2, 0, 2)));
        assertFalse(cylinder.contains(new Offset(0, 2, 0)));
    }

    @Test
    void sphereIsRound() {
        List<Offset> sphere = Shapes.sphere(2, Shapes.NO_CAP);
        assertEquals(33, sphere.size());
        assertFalse(sphere.contains(new Offset(2, 2, 0)));
        assertTrue(sphere.contains(new Offset(0, 0, -2)));
    }

    @Test
    void cubeIsSizedBySide() {
        assertEquals(27, Shapes.cube(1, Shapes.NO_CAP).size());
        assertEquals(125, Shapes.cube(2, Shapes.NO_CAP).size());
    }

    @Test
    void lineStartsOneBlockAwayAlongTheAxis() {
        List<Offset> line = Shapes.line(0, 0, -1, 4, Shapes.NO_CAP);
        assertEquals(
                List.of(new Offset(0, 0, -1), new Offset(0, 0, -2), new Offset(0, 0, -3), new Offset(0, 0, -4)),
                line);
    }

    @Test
    void coneWidensWithDistance() {
        List<Offset> cone = Shapes.cone(1, 0, 0, 4, 0.5, Shapes.NO_CAP);
        // step 1: width 0 (1), step 2: width 1 (9), step 3: width 1 (9), step 4: width 2 (25)
        assertEquals(44, cone.size());
        assertTrue(cone.contains(new Offset(4, 2, -2)));
        assertFalse(cone.contains(new Offset(1, 1, 0)));
        assertEquals(4, Shapes.cone(0, 1, 0, 4, 0, Shapes.NO_CAP).size());
    }

    @Test
    void shapesAreNearestFirst() {
        // A cap that cuts sorts the list, nearest first.
        List<Offset> cube = Shapes.cube(2, 100);
        assertEquals(100, cube.size());
        assertEquals(new Offset(0, 0, 0), cube.get(0));
        for (int i = 1; i < cube.size(); i++) {
            assertTrue(cube.get(i - 1).distanceSquared() <= cube.get(i).distanceSquared());
        }
    }

    @Test
    void capKeepsTheNearest() {
        assertEquals(5, Shapes.square(3, 5).size());
        assertEquals(3, Shapes.disc(3, 3).size());
        assertEquals(10, Shapes.sphere(4, 10).size());
        assertEquals(1, Shapes.cube(2, 1).size());
        assertEquals(2, Shapes.line(1, 0, 0, 9, 2).size());
        assertEquals(7, Shapes.cone(0, 0, 1, 6, 0.5, 7).size());
        assertEquals(new Offset(0, 0, 0), Shapes.cube(2, 1).get(0));
        assertEquals(0, Shapes.square(2, 0).size());
        assertEquals(0, Shapes.square(2, -3).size());
    }

    @Test
    void lineNeedsOneAxis() {
        assertThrows(IllegalArgumentException.class, () -> Shapes.line(1, 1, 0, 3, Shapes.NO_CAP));
        assertThrows(IllegalArgumentException.class, () -> Shapes.cone(0, 0, 0, 3, 0.5, Shapes.NO_CAP));
    }
}
