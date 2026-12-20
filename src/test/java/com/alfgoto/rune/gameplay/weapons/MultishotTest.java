package com.alfgoto.rune.gameplay.weapons;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.gameplay.effects.Stacking;
import java.util.List;
import org.junit.jupiter.api.Test;

class MultishotTest {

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
    }

    @Test
    void extraShotsFanAroundTheBaseShot() {
        assertEquals(4, Multishot.yawOffset(0, 4), 1e-9);
        assertEquals(-4, Multishot.yawOffset(1, 4), 1e-9);
        assertEquals(8, Multishot.yawOffset(2, 4), 1e-9);
        assertEquals(-8, Multishot.yawOffset(3, 4), 1e-9);
    }
}
