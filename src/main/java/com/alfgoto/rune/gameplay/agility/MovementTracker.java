package com.alfgoto.rune.gameplay.agility;

import com.alfgoto.rune.gameplay.jobs.MovementMode;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Turns the positions of players, read on a beat, into blocks they moved by themselves (docs/jobs/agility.md, "XP").
 *
 * <ul>
 *   <li>Only the horizontal distance counts, except while climbing. Falling gives nothing.
 *   <li>Without a movement key nothing counts, and on foot, in a boat or on a mount the player must go the way they
 *       push: currents, pushes and pistons carrying them give nothing.
 *   <li>Pigs and striders need no key, but the rider must have turned their view lately.
 *   <li>Gliding needs no key: every horizontal direction counts.
 *   <li>After a knockback or a piston, nothing counts until the player has settled again.
 *   <li>A jump in position (teleport) gives nothing.
 * </ul>
 *
 * <p>Blocks are kept per {@link MovementMode} and handed out in groups, so nothing happens on every step.
 */
final class MovementTracker {

    /** A full group of blocks moved in one mode. */
    record Moved(MovementMode mode, double blocks) {}

    /** Covers floating point error when many small steps add up to a full group. */
    private static final double EPSILON = 1e-6;

    /** A view turned by less than this, in degrees, has not moved. */
    private static final float LOOK_EPSILON = 0.5f;

    private static final class State {
        @Nullable MovementSample last;
        boolean pushed;
        int pushedBeats;
        int beatsSinceLook;
        final Map<MovementMode, Double> blocks = new EnumMap<>(MovementMode.class);
    }

    private final Map<UUID, State> states = new HashMap<>();
    private final double group;
    private final double maxStep;
    private final double maxRideStep;
    private final int pushGraceBeats;
    private final int stickLookBeats;

    MovementTracker(MovementSettings settings) {
        this.group = settings.eventBlocks();
        this.maxStep = settings.maxBlocksPerTick() * settings.checkTicks();
        this.maxRideStep = settings.maxRideBlocksPerTick() * settings.checkTicks();
        this.pushGraceBeats = Math.ceilDiv(settings.pushGraceTicks(), settings.checkTicks());
        this.stickLookBeats = Math.ceilDiv(settings.stickLookTicks(), settings.checkTicks());
    }

    /**
     * One beat of one player. {@code now} is null when they cannot earn anything.
     *
     * @return the group of blocks this beat completed, if any
     */
    Optional<Moved> beat(UUID player, @Nullable MovementSample now) {
        State state = states.computeIfAbsent(player, id -> new State());
        MovementSample before = state.last;
        state.last = now;
        if (now == null) {
            return Optional.empty();
        }
        if (state.pushed) {
            state.pushedBeats = Math.max(0, state.pushedBeats - 1);
            state.pushed = state.pushedBeats > 0 || !now.settled();
            return Optional.empty();
        }
        // Getting on or off a vehicle moves the player: that way does not count.
        if (before == null || !before.world().equals(now.world()) || !Objects.equals(vehicle(before), vehicle(now))) {
            state.beatsSinceLook = 0;
            return Optional.empty();
        }
        boolean looked = Math.abs(now.yaw() - before.yaw()) > LOOK_EPSILON || now.keys().any();
        state.beatsSinceLook = looked ? 0 : state.beatsSinceLook + 1;
        double dx = now.x() - before.x();
        double dy = now.y() - before.y();
        double dz = now.z() - before.z();
        MovementMode mode;
        double distance;
        if (before.climbing() && now.climbing()) {
            mode = MovementMode.CLIMB;
            distance = now.keys().any() ? Math.sqrt(dx * dx + dy * dy + dz * dz) : 0;
        } else {
            Ride ride = now.ride();
            if (ride != null) {
                mode = ride.mode();
            } else {
                mode = now.swimming() ? MovementMode.SWIM : MovementMode.WALK;
            }
            distance = byThemselves(state, now, dx, dz) ? Math.hypot(dx, dz) : 0;
        }
        if (distance <= 0 || distance > (now.ride() == null ? maxStep : maxRideStep)) {
            return Optional.empty();
        }
        double total = state.blocks.getOrDefault(mode, 0.0) + distance;
        if (total + EPSILON < group) {
            state.blocks.put(mode, total);
            return Optional.empty();
        }
        double full = Math.floor((total + EPSILON) / group) * group;
        state.blocks.put(mode, Math.max(0, total - full));
        return Optional.of(new Moved(mode, full));
    }

    /** The player was moved somewhere else (teleport): the way there does not count. */
    void interrupt(UUID player) {
        State state = states.get(player);
        if (state != null) {
            state.last = null;
        }
    }

    /** The player was pushed (knockback, piston): nothing counts until they have settled. */
    void push(UUID player) {
        State state = states.computeIfAbsent(player, id -> new State());
        state.pushed = true;
        state.pushedBeats = pushGraceBeats;
    }

    /** The player left. */
    void forget(UUID player) {
        states.remove(player);
    }

    private boolean byThemselves(State state, MovementSample now, double dx, double dz) {
        Ride ride = now.ride();
        Ride.Steering steering = ride == null ? Ride.Steering.KEYS : ride.steering();
        return switch (steering) {
            case KEYS -> goesWhereTheyPush(now, dx, dz);
            case LOOK -> state.beatsSinceLook < stickLookBeats && goesWhereTheyLook(now, dx, dz);
            case FREE -> true;
        };
    }

    private static @Nullable UUID vehicle(MovementSample sample) {
        Ride ride = sample.ride();
        return ride == null ? null : ride.vehicle();
    }

    private static boolean goesWhereTheyLook(MovementSample now, double dx, double dz) {
        double yaw = Math.toRadians(now.yaw());
        return -Math.sin(yaw) * dx + Math.cos(yaw) * dz > EPSILON;
    }

    /** Whether the movement goes the way of the held keys (less than a quarter turn away from them). */
    private static boolean goesWhereTheyPush(MovementSample now, double dx, double dz) {
        MovementSample.Keys keys = now.keys();
        int ahead = (keys.forward() ? 1 : 0) - (keys.backward() ? 1 : 0);
        int side = (keys.right() ? 1 : 0) - (keys.left() ? 1 : 0);
        double yaw = Math.toRadians(now.yaw());
        // Forward is (-sin, cos); right is (-cos, -sin).
        double pushX = -Math.sin(yaw) * ahead - Math.cos(yaw) * side;
        double pushZ = Math.cos(yaw) * ahead - Math.sin(yaw) * side;
        return dx * pushX + dz * pushZ > EPSILON;
    }
}
