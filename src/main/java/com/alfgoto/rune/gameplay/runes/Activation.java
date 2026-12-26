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
 * @param run the effect itself: true when it really did something
 * @param again the echo (the Echo Rune): true when it did something. It is free and never echoes itself
 * @param stillRunning true while an effect that lasts runs. A use that starts while it is true turns it off: no echo
 * @param floorSeconds no reduction (Recharge...) brings the cooldown below this. 0 = no floor (Dash: 4)
 * @param quiet true = no "X used. Cooldown: Ns" on the action bar (Dash). "X is recharging" is still shown
 * @param cooldownAtEnd true = the cooldown starts when the effect ends ({@link Activations#ended}), so
 *     {@code cooldownSeconds} is 0 (Turret, Flying Sword, Worm Form). It still counts as an effect with a cooldown
 */
public record Activation(
        String key,
        Component name,
        double cooldownSeconds,
        BooleanSupplier run,
        BooleanSupplier again,
        BooleanSupplier stillRunning,
        double floorSeconds,
        boolean quiet,
        boolean cooldownAtEnd) {

    public Activation {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(run, "run");
        again = again == null ? run : again;
        stillRunning = stillRunning == null ? () -> false : stillRunning;
    }

    /** An effect with a cooldown, an echo that is the same as {@code run}, and that does not last. */
    public static Activation of(String key, Component name, double cooldownSeconds, BooleanSupplier run) {
        return new Activation(key, name, cooldownSeconds, run, null, null, 0, false, false);
    }

    public Activation withAgain(BooleanSupplier again) {
        return new Activation(key, name, cooldownSeconds, run, again, stillRunning, floorSeconds, quiet, cooldownAtEnd);
    }

    public Activation withStillRunning(BooleanSupplier stillRunning) {
        return new Activation(key, name, cooldownSeconds, run, again, stillRunning, floorSeconds, quiet, cooldownAtEnd);
    }

    /** The cooldown never goes below {@code floorSeconds}, Recharge included. */
    public Activation withFloor(double floorSeconds) {
        return new Activation(key, name, cooldownSeconds, run, again, stillRunning, floorSeconds, quiet, cooldownAtEnd);
    }

    /** No "used" message on the action bar ("recharging" is still shown). */
    public Activation asQuiet() {
        return new Activation(key, name, cooldownSeconds, run, again, stillRunning, floorSeconds, true, cooldownAtEnd);
    }

    /** The cooldown starts at the real end of the effect: it has one, even if {@code cooldownSeconds} is 0. */
    public Activation withCooldownAtEnd() {
        return new Activation(key, name, cooldownSeconds, run, again, stillRunning, floorSeconds, quiet, true);
    }

    /** True when this effect has a cooldown (so Blood Price makes it cost hearts). Charged Jump, Boomerang: false. */
    public boolean hasCooldown() {
        return cooldownSeconds > 0 || cooldownAtEnd;
    }
}
