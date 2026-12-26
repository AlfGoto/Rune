package com.alfgoto.rune.gameplay.runes;

import java.util.Objects;
import java.util.function.BooleanSupplier;
import net.kyori.adventure.text.Component;

/**
 * One active effect that a player input triggers, described for {@link Activations#use}.
 *
 * @param key Rune id or {@code trait:<id>}: the key of its cooldown
 * @param name its name on the action bar
 * @param cooldownSeconds the cooldown, in seconds before Recharge. 0 or less = no cooldown (Charged Jump)
 * @param floorSeconds no Recharge brings the cooldown below this (Dash: 4 s)
 * @param run the effect itself: true when it really did something
 * @param again the echo (the Echo Rune): true when it did something. It is free and never echoes itself
 * @param stillRunning true while an effect that lasts runs. A use that starts while it is true turns it off: no echo
 */
public record Activation(
        String key,
        Component name,
        double cooldownSeconds,
        double floorSeconds,
        BooleanSupplier run,
        BooleanSupplier again,
        BooleanSupplier stillRunning) {

    public Activation {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(run, "run");
        again = again == null ? run : again;
        stillRunning = stillRunning == null ? () -> false : stillRunning;
    }

    /** An effect with a cooldown, no floor, an echo that is the same as {@code run}, and that does not last. */
    public static Activation of(String key, Component name, double cooldownSeconds, BooleanSupplier run) {
        return new Activation(key, name, cooldownSeconds, 0, run, null, null);
    }

    public Activation withFloor(double floorSeconds) {
        return new Activation(key, name, cooldownSeconds, floorSeconds, run, again, stillRunning);
    }

    public Activation withAgain(BooleanSupplier again) {
        return new Activation(key, name, cooldownSeconds, floorSeconds, run, again, stillRunning);
    }

    public Activation withStillRunning(BooleanSupplier stillRunning) {
        return new Activation(key, name, cooldownSeconds, floorSeconds, run, again, stillRunning);
    }
}
