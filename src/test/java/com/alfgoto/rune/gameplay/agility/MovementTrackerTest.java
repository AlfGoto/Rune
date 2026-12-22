package com.alfgoto.rune.gameplay.agility;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.gameplay.jobs.MovementMode;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MovementTrackerTest {

    private static final MovementSettings SETTINGS = new MovementSettings(0.1, 10, 4, 10, 3, 8, 200);
    private static final UUID PLAYER = UUID.randomUUID();
    private static final UUID WORLD = UUID.randomUUID();

    /** Yaw 0 faces +Z, so "forward" moves along +Z. */
    private static final MovementSample.Keys FORWARD = new MovementSample.Keys(true, false, false, false, false, false);

    private static final MovementSample.Keys NONE = new MovementSample.Keys(false, false, false, false, false, false);
    private static final MovementSample.Keys JUMP = new MovementSample.Keys(false, false, false, false, true, false);

    private final MovementTracker tracker = new MovementTracker(SETTINGS);
    private final List<MovementTracker.Moved> moved = new ArrayList<>();

    private void beat(MovementSample sample) {
        tracker.beat(PLAYER, sample).ifPresent(moved::add);
    }

    private static MovementSample at(
            double x, double y, double z, MovementSample.Keys keys, boolean climbing, boolean water) {
        return new MovementSample(WORLD, x, y, z, 0, keys, climbing, water, true);
    }

    private static MovementSample walk(double z, MovementSample.Keys keys) {
        return at(0, 64, z, keys, false, false);
    }

    private double blocks() {
        return moved.stream().mapToDouble(MovementTracker.Moved::blocks).sum();
    }

    @Test
    void walkingGivesBlocksInGroupsOfTen() {
        for (int i = 0; i <= 100; i++) {
            beat(walk(i, FORWARD));
        }
        assertEquals(10, moved.size());
        assertEquals(100, blocks(), 1e-6);
        assertEquals(MovementMode.WALK, moved.getFirst().mode());
        assertEquals(10, blocks() * SETTINGS.xpPerBlock(), 1e-6);
    }

    @Test
    void swimmingCountsTheHorizontalDistanceOnly() {
        for (int i = 0; i <= 20; i++) {
            beat(at(0, 60 - i, i, FORWARD, false, true));
        }
        assertEquals(20, blocks(), 1e-6);
        assertEquals(MovementMode.SWIM, moved.getFirst().mode());
    }

    @Test
    void climbingCountsTheHeight() {
        for (int i = 0; i <= 20; i++) {
            beat(at(0, 64 + i * 0.5, 0, JUMP, true, false));
        }
        assertEquals(10, blocks(), 1e-6);
        assertEquals(MovementMode.CLIMB, moved.getFirst().mode());
    }

    @Test
    void slidingDownALadderWithNoKeyGivesNothing() {
        for (int i = 0; i <= 100; i++) {
            beat(at(0, 100 - i * 0.5, 0, NONE, true, false));
        }
        assertEquals(List.of(), moved);
    }

    @Test
    void fallingAndJumpingOnTheSpotGiveNothing() {
        for (int i = 0; i <= 100; i++) {
            beat(at(0, 300 - i * 2, 0, FORWARD, false, false));
        }
        for (int i = 0; i <= 100; i++) {
            beat(at(0, 64 + (i % 2), 0, JUMP, false, false));
        }
        assertEquals(List.of(), moved);
    }

    @Test
    void beingCarriedWithNoKeyGivesNothing() {
        for (int i = 0; i <= 100; i++) {
            beat(at(0, 62, i, NONE, false, true));
        }
        assertEquals(List.of(), moved);
    }

    @Test
    void beingCarriedAgainstTheHeldKeyGivesNothing() {
        for (int i = 0; i <= 100; i++) {
            beat(at(0, 62, -i, FORWARD, false, true));
        }
        assertEquals(List.of(), moved);
    }

    @Test
    void sidewaysKeysCountTheirOwnDirection() {
        // Facing +Z, right is -X.
        MovementSample.Keys right = new MovementSample.Keys(false, false, false, true, false, false);
        for (int i = 0; i <= 10; i++) {
            beat(at(-i, 64, 0, right, false, false));
        }
        assertEquals(10, blocks(), 1e-6);
    }

    @Test
    void aPushGivesNothingUntilItIsOver() {
        beat(walk(0, FORWARD));
        tracker.push(PLAYER);
        // 10 ticks of grace are 3 beats of 4 ticks.
        for (int i = 1; i <= 3; i++) {
            beat(walk(i * 8, FORWARD));
        }
        for (int i = 1; i <= 10; i++) {
            beat(walk(24 + i, FORWARD));
        }
        assertEquals(10, blocks(), 1e-6);
    }

    @Test
    void aPushLastsUntilThePlayerLands() {
        beat(walk(0, FORWARD));
        tracker.push(PLAYER);
        for (int i = 1; i <= 50; i++) {
            beat(new MovementSample(WORLD, 0, 80, i, 0, FORWARD, false, false, false));
        }
        assertEquals(List.of(), moved);
    }

    @Test
    void aTeleportGivesNothing() {
        beat(walk(0, FORWARD));
        tracker.interrupt(PLAYER);
        beat(walk(11, FORWARD));
        // A jump in position no event told about is too fast to be movement.
        beat(walk(5000, FORWARD));
        // Another world.
        beat(new MovementSample(UUID.randomUUID(), 0, 64, 5011, 0, FORWARD, false, false, true));
        assertEquals(List.of(), moved);
    }

    @Test
    void timeNotOnFootDoesNotCount() {
        beat(walk(0, FORWARD));
        beat(null); // in a boat, Creative...
        beat(walk(11, FORWARD));
        assertEquals(List.of(), moved);
    }

    @Test
    void eachModeKeepsItsOwnBlocks() {
        for (int i = 0; i <= 9; i++) {
            beat(walk(i, FORWARD));
        }
        for (int i = 10; i <= 18; i++) {
            beat(at(0, 62, i, FORWARD, false, true));
        }
        assertEquals(List.of(), moved);
        beat(walk(19, FORWARD));
        assertEquals(List.of(new MovementTracker.Moved(MovementMode.WALK, 10)), moved);
    }
}
