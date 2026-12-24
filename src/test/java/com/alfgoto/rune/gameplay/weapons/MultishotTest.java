package com.alfgoto.rune.gameplay.weapons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.gameplay.effects.Stacking;
import java.util.List;
import org.bukkit.util.Vector;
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

    @Test
    void theConeGoesRightLeftUpAndDown() {
        Vector aim = new Vector(0, 0, 1);

        assertTrue(Multishot.cone(aim, 0, 1, 4).getX() < 0, "right of a player who looks south is west");
        assertTrue(Multishot.cone(aim, 1, 1, 4).getX() > 0);
        assertTrue(Multishot.cone(aim, 2, 1, 4).getY() > 0);
        assertTrue(Multishot.cone(aim, 3, 1, 4).getY() < 0);
    }

    @Test
    void theConeStaysRoundAtAnyAimAndNeverPassesTheMax() {
        for (Vector aim : List.of(new Vector(0, 0, 1), new Vector(2, 3, -1), new Vector(0, -1, 0))) {
            for (int i = 0; i < 48; i++) {
                Vector shot = Multishot.cone(aim, i, 1, 4);
                assertEquals(Math.min(4, i / 8 + 1), Math.toDegrees(aim.angle(shot)), 1e-2, aim + " #" + i);
                assertEquals(aim.length(), shot.length(), 1e-9);
            }
        }
    }
}
