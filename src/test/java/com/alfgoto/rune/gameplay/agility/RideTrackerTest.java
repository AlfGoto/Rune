package com.alfgoto.rune.gameplay.agility;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.gameplay.jobs.MovementMode;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Boats, mounts and gliding in {@link MovementTracker}. */
class RideTrackerTest {

    private static final MovementSettings SETTINGS = new MovementSettings(0.1, 10, 4, 10, 3, 8, 40);
    private static final UUID PLAYER = UUID.randomUUID();
    private static final UUID WORLD = UUID.randomUUID();
    private static final UUID VEHICLE = UUID.randomUUID();

    private static final MovementSample.Keys NONE = new MovementSample.Keys(false, false, false, false, false, false);
    private static final MovementSample.Keys FORWARD = new MovementSample.Keys(true, false, false, false, false, false);
    private static final MovementSample.Keys BACK = new MovementSample.Keys(false, true, false, false, false, false);

    private static final Ride BOAT = new Ride(MovementMode.BOAT, Ride.Steering.KEYS, VEHICLE);
    private static final Ride HORSE = new Ride(MovementMode.MOUNT, Ride.Steering.KEYS, VEHICLE);
    private static final Ride PIG = new Ride(MovementMode.MOUNT, Ride.Steering.LOOK, VEHICLE);

    private final MovementTracker tracker = new MovementTracker(SETTINGS);
    private final List<MovementTracker.Moved> moved = new ArrayList<>();

    private void beat(MovementSample sample) {
        tracker.beat(PLAYER, sample).ifPresent(moved::add);
    }

    /** Yaw 0 faces +Z. */
    private static MovementSample at(double z, float yaw, MovementSample.Keys keys, Ride ride) {
        return new MovementSample(WORLD, 0, 64, z, yaw, keys, false, false, true, ride);
    }

    /** Moves {@code blocks} along +Z, {@code step} blocks a beat. */
    private void travel(int blocks, int step, MovementSample.Keys keys, Ride ride) {
        for (int z = 0; z <= blocks; z += step) {
            beat(at(z, 0, keys, ride));
        }
    }

    private double blocks(MovementMode mode) {
        return moved.stream()
                .filter(m -> m.mode() == mode)
                .mapToDouble(MovementTracker.Moved::blocks)
                .sum();
    }

    @Test
    void rowingABoatGivesAPointOfXpEveryTenBlocks() {
        travel(100, 1, FORWARD, BOAT);
        assertEquals(100, blocks(MovementMode.BOAT), 1e-6);
        assertEquals(10, blocks(MovementMode.BOAT) * SETTINGS.xpPerBlock(), 1e-6);
    }

    @Test
    void aFastBoatOnIceIsNotATeleport() {
        travel(140, 14, FORWARD, BOAT); // 3.5 blocks per tick
        assertEquals(140, blocks(MovementMode.BOAT), 1e-6);
    }

    @Test
    void aDriftingBoatGivesNothing() {
        travel(100, 1, NONE, BOAT);
        assertEquals(List.of(), moved);
    }

    @Test
    void aBoatCarriedAgainstTheOarsGivesNothing() {
        travel(100, 1, BACK, BOAT);
        assertEquals(List.of(), moved);
    }

    @Test
    void steeringAMountCounts() {
        travel(100, 2, FORWARD, HORSE);
        assertEquals(100, blocks(MovementMode.MOUNT), 1e-6);
    }

    @Test
    void aMountThatWalksByItselfGivesNothing() {
        travel(100, 1, NONE, HORSE);
        assertEquals(List.of(), moved);
    }

    @Test
    void aPigCountsWithNoKeyWhileTheRiderLooksAround() {
        for (int i = 0; i <= 100; i++) {
            beat(at(i, (i % 2) * 2, NONE, PIG));
        }
        assertEquals(100, blocks(MovementMode.MOUNT), 1e-6);
    }

    @Test
    void aPigStopsCountingWhenTheRiderIsAway() {
        travel(100, 1, NONE, PIG);
        // The view never turns: only 40 ticks (10 beats) are allowed, less than a group of blocks.
        assertEquals(List.of(), moved);
    }

    @Test
    void aPigCarriedBackwardsGivesNothing() {
        for (int i = 0; i <= 100; i++) {
            beat(at(-i, (i % 2) * 2, NONE, PIG));
        }
        assertEquals(List.of(), moved);
    }

    @Test
    void glidingCountsTheHorizontalDistanceWithNoKey() {
        for (int i = 0; i <= 10; i++) {
            beat(new MovementSample(WORLD, i * 6, 200 - i * 3, i * 8, 0, NONE, false, false, true, Ride.GLIDE));
        }
        assertEquals(100, blocks(MovementMode.GLIDE), 1e-6);
    }

    @Test
    void gettingInOrOutOfAVehicleDoesNotCount() {
        beat(new MovementSample(WORLD, 0, 64, 0, 0, FORWARD, false, false, true));
        beat(at(11, 0, FORWARD, BOAT));
        beat(new MovementSample(WORLD, 0, 64, 22, 0, FORWARD, false, false, true));
        assertEquals(List.of(), moved);
    }
}
