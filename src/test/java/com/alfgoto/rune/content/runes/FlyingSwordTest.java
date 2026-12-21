package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.util.Transformation;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class FlyingSwordTest {

    @Test
    void secondsBecomeTicksAndZeroIsUnlimited() {
        assertEquals(100, FlyingSwordModule.ticksOf(5));
        assertEquals(200, FlyingSwordModule.ticksOf(10));
        assertEquals(400, FlyingSwordModule.ticksOf(20));
        assertEquals(1200, FlyingSwordModule.ticksOf(60));
        assertEquals(FlyingSwordModule.UNLIMITED, FlyingSwordModule.ticksOf(0));
    }

    @Test
    void aTimedFlightEndsOnItsLastTick() {
        var clock = new FlyingSwordModule.Clock(FlyingSwordModule.ticksOf(5));
        for (int i = 1; i < 100; i++) {
            assertFalse(clock.tick(), "tick " + i);
        }
        assertTrue(clock.tick());
    }

    @Test
    void theSwordDropsByTheCurrentHeightPlusTheGap() {
        assertEquals(1.8 + FlyingSwordModule.GAP, FlyingSwordModule.seatDrop(1.8), 1e-9);
        assertEquals(3.6 + FlyingSwordModule.GAP, FlyingSwordModule.seatDrop(3.6), 1e-9);
    }

    @Test
    void anUnlimitedFlightNeverEndsByItself() {
        var clock = new FlyingSwordModule.Clock(FlyingSwordModule.ticksOf(0));
        for (int i = 0; i < 200_000; i++) {
            assertFalse(clock.tick());
        }
    }

    @Test
    void theBladePointsWhereThePlayerLooks() {
        // Minecraft forward for a yaw: (-sin yaw, cos yaw) on (x, z).
        for (float yaw : new float[] {0, 90, 180, -90}) {
            var blade = bladeDirection(yaw, 4f);
            assertEquals(-Math.sin(Math.toRadians(yaw)), blade.x, 1e-4, "x at yaw " + yaw);
            assertEquals(0, blade.y, 1e-4, "flat at yaw " + yaw);
            assertEquals(Math.cos(Math.toRadians(yaw)), blade.z, 1e-4, "z at yaw " + yaw);
        }
    }

    /** The direction the blade points to for a yaw in degrees, read from the transformation (same angle as follow). */
    private static Vector3f bladeDirection(float yawDegrees, float scale) {
        double yaw = Math.toRadians(yawDegrees);
        Transformation t = com.alfgoto.rune.gameplay.weapons.BladeOrbits.transformation(Math.atan2(Math.cos(yaw), -Math.sin(yaw)), scale);
        // The sprite's blade points up-right in its plane: the diagonal (1, 1, 0) of the item.
        return new Vector3f(1, 1, 0).normalize().rotate(t.getLeftRotation());
    }
}
