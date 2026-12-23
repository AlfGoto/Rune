package com.alfgoto.rune.gameplay.fishing;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.ToDoubleFunction;
import org.bukkit.Location;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Player;

/**
 * Makes fish come faster where the bobber is (a Golden Spot): the wait for a bite, then the swim of the fish to the
 * bobber. The catch window is never touched.
 *
 * <p>The bobber is not in the water yet when the line is cast, so this is read on every tick: whatever the hook counted
 * down since the last tick, it counts down {@code speed - 1} times more. So rods, Runes and the weather multiply with
 * it, a line already waiting speeds up, and it goes back to normal by itself. The game counts nothing down in lava:
 * {@link LavaBobbers} applies {@link #speed} to its own countdowns.
 */
public final class BiteSpeed {

    private final List<ToDoubleFunction<Location>> speeds = new ArrayList<>();
    private final Map<UUID, Line> lines = new HashMap<>();

    BiteSpeed() {}

    /** Adds a speed that comes from where the bobber is ({@code 2} = twice as fast, {@code 1} = no change). */
    public void add(ToDoubleFunction<Location> speed) {
        speeds.add(speed);
    }

    /** Drops the line of a player who left: {@link #beat} will not run for them again. */
    void forget(UUID player) {
        lines.remove(player);
    }

    /** One tick of this player's line, if they have one out. */
    void beat(Player player) {
        FishHook hook = player.getFishHook();
        double speed = hook == null ? 1 : speed(hook.getLocation());
        if (speed <= 1) {
            lines.remove(player.getUniqueId());
            return;
        }
        Line line = lines.get(player.getUniqueId());
        if (line == null || !line.hook.equals(hook.getUniqueId())) {
            line = new Line(hook.getUniqueId(), hook.getWaitTime(), hook.getTimeUntilBite());
            lines.put(player.getUniqueId(), line);
            return;
        }
        int wait = hook.getWaitTime();
        int fasterWait = line.wait.speedUp(wait, speed);
        if (fasterWait != wait) {
            hook.setWaitTime(fasterWait);
        }
        int swim = hook.getTimeUntilBite();
        int fasterSwim = line.swim.speedUp(swim, speed);
        if (fasterSwim != swim) {
            hook.setTimeUntilBite(fasterSwim);
        }
    }

    /** How fast fish come to a bobber here: every added speed, multiplied. */
    double speed(Location bobber) {
        double total = 1;
        for (ToDoubleFunction<Location> speed : speeds) {
            total *= speed.applyAsDouble(bobber);
        }
        return total;
    }

    /** The two countdowns of one line. */
    private static final class Line {
        private final UUID hook;
        private final Countdown wait;
        private final Countdown swim;

        private Line(UUID hook, int wait, int swim) {
            this.hook = hook;
            this.wait = new Countdown(wait);
            this.swim = new Countdown(swim);
        }
    }

    private static final class Countdown {
        private int last;

        /** Part of a tick not taken off yet (a speed like 1.5). */
        private double owed;

        private Countdown(int last) {
            this.last = last;
        }

        /** The value to set, from the value now. It never reaches 0: the game must end a countdown itself. */
        private int speedUp(int now, double speed) {
            if (now <= 0) {
                last = now;
                owed = 0;
                return now;
            }
            // A value that went up is a new countdown: nothing to add yet.
            owed += Math.max(0, last - now) * (speed - 1);
            int extra = (int) owed;
            owed -= extra;
            last = Math.max(1, now - extra);
            return last;
        }
    }
}
