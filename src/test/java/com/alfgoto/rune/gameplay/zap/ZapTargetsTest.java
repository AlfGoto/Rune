package com.alfgoto.rune.gameplay.zap;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class ZapTargetsTest {

    @Test
    void takesTheNearestFirst() {
        assertEquals(List.of(1, 4), ZapTargets.nearest(List.of(9, 4, 16, 1), d -> d, 2));
    }

    @Test
    void takesAllWhenFewer() {
        assertEquals(List.of(2, 3), ZapTargets.nearest(List.of(3, 2), d -> d, 5));
    }

    @Test
    void takesNothingForZero() {
        assertEquals(List.of(), ZapTargets.nearest(List.of(3, 2), d -> d, 0));
    }

    @Test
    void dropsCandidatesOutsideTheRadius() {
        assertEquals(List.of(25, 100), ZapTargets.within(List.of(25, 101, 100), d -> d, 10));
    }
}
