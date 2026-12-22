package com.alfgoto.rune.foundations.input;

import com.alfgoto.rune.foundations.input.JumpPressEvent.Where;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.LongSupplier;
import org.bukkit.Bukkit;
import org.bukkit.Input;
import org.bukkit.entity.Boat;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.player.PlayerInputEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * The one place movement keys are read ({@link PlayerInputEvent}). It fires {@link DoubleTapEvent} and
 * {@link JumpPressEvent}, and tells how long sneak has been held ({@link #sneakSeconds}).
 *
 * <p>A double tap is two presses of the same direction within the window, with no other direction pressed in
 * between (so strafing left, right, left is not one). After a double tap, a third press starts over.
 *
 * <p>The press that opens the wings is not a press "while gliding": the client opens them just before it sends the
 * key, so without this one press would open the wings and also count as gliding (docs/jobs/agility.md, "Space in the
 * air").
 */
public final class KeyReader implements Listener {

    private final LongSupplier millis;
    private final long doubleTapMillis;
    private final Map<UUID, State> states = new HashMap<>();

    /** The keys held now, and the times that matter. */
    private static final class State {
        final Map<Direction, Boolean> held = new EnumMap<>(Direction.class);
        Direction lastTap;
        long lastTapAt;
        boolean jump;
        boolean sneak;
        long sneakSince;
        /** The player's age in ticks when the wings last opened, or null. */
        Integer glidingSince;
    }

    public KeyReader(long doubleTapMillis) {
        this(doubleTapMillis, System::currentTimeMillis);
    }

    /** {@code millis} is the clock, so tests can move time. */
    KeyReader(long doubleTapMillis, LongSupplier millis) {
        this.doubleTapMillis = doubleTapMillis;
        this.millis = millis;
    }

    /** How long {@code player} has been holding sneak, in seconds; 0 when they are not. */
    public double sneakSeconds(Player player) {
        State state = states.get(player.getUniqueId());
        return state == null || !state.sneak ? 0 : (millis.getAsLong() - state.sneakSince) / 1000.0;
    }

    @EventHandler
    public void onInput(PlayerInputEvent event) {
        Player player = event.getPlayer();
        Input input = event.getInput();
        State state = states.computeIfAbsent(player.getUniqueId(), id -> new State());
        long now = millis.getAsLong();

        if (input.isSneak() && !state.sneak) {
            state.sneakSince = now;
        }
        state.sneak = input.isSneak();

        boolean jumpPressed = input.isJump() && !state.jump;
        state.jump = input.isJump();

        Direction tapped = null;
        for (Direction direction : Direction.values()) {
            boolean down = down(input, direction);
            boolean was = Boolean.TRUE.equals(state.held.put(direction, down));
            if (!down || was) {
                continue;
            }
            if (state.lastTap == direction && now - state.lastTapAt <= doubleTapMillis) {
                tapped = direction;
                state.lastTap = null;
            } else {
                state.lastTap = direction;
                state.lastTapAt = now;
            }
        }

        if (tapped != null) {
            Bukkit.getPluginManager().callEvent(new DoubleTapEvent(player, tapped, state.sneak));
        }
        if (jumpPressed) {
            Bukkit.getPluginManager().callEvent(new JumpPressEvent(player, where(player, state), sneakSeconds(player)));
        }
    }

    /** Remembers when the wings opened (not when something cancelled it, like a Double Jump left). */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGlide(EntityToggleGlideEvent event) {
        if (event.isGliding() && event.getEntity() instanceof Player player) {
            states.computeIfAbsent(player.getUniqueId(), id -> new State()).glidingSince = player.getTicksLived();
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        states.remove(event.getPlayer().getUniqueId());
    }

    private static boolean down(Input input, Direction direction) {
        return switch (direction) {
            case FORWARD -> input.isForward();
            case BACK -> input.isBackward();
            case LEFT -> input.isLeft();
            case RIGHT -> input.isRight();
        };
    }

    private static Where where(Player player, State state) {
        Entity vehicle = player.getVehicle();
        if (vehicle != null) {
            return vehicle instanceof Boat ? Where.BOAT : Where.MOUNT;
        }
        boolean justOpened = state.glidingSince != null && player.getTicksLived() - state.glidingSince <= 1;
        if (player.isGliding() && !justOpened) {
            return Where.GLIDING;
        }
        if (player.isOnGround()) {
            return Where.GROUND;
        }
        return player.isInWater() ? Where.WATER : Where.AIR;
    }
}
