package com.alfgoto.rune.content.runes;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * Who has not walked for a while. Fed by a Heartbeat. Walking is a horizontal move; a move up or down counts only
 * while gliding, swimming, climbing or flying, so a jump on the spot keeps the player still
 * (docs/cursed-runes/rooted.md).
 */
final class Stillness {

    /** Less than this is not a move (blocks, squared). */
    private static final double MOVE_SQUARED = 0.01 * 0.01;

    private static final class State {
        Location last;
        long ticks;
    }

    private final long needed;
    private final Map<UUID, State> states = new HashMap<>();

    Stillness(long neededTicks) {
        this.needed = neededTicks;
    }

    /** Reads the position of {@code player}, {@code ticks} after the last read. True if still / moving flipped. */
    boolean sample(Player player, long ticks) {
        State state = states.computeIfAbsent(player.getUniqueId(), id -> new State());
        boolean was = state.ticks >= needed;
        Location now = player.getLocation();
        state.ticks = state.last == null || moved(player, state.last, now) ? 0 : state.ticks + ticks;
        state.last = now;
        return was != state.ticks >= needed;
    }

    boolean isStill(Player player) {
        State state = states.get(player.getUniqueId());
        return state != null && state.ticks >= needed;
    }

    void forget(Player player) {
        states.remove(player.getUniqueId());
    }

    private static boolean moved(Player player, Location from, Location to) {
        if (!from.getWorld().equals(to.getWorld())) {
            return true;
        }
        double x = to.getX() - from.getX();
        double z = to.getZ() - from.getZ();
        if (x * x + z * z > MOVE_SQUARED) {
            return true;
        }
        double y = to.getY() - from.getY();
        boolean upIsTravel = player.isGliding() || player.isSwimming() || player.isClimbing() || player.isFlying();
        return upIsTravel && y * y > MOVE_SQUARED;
    }
}
