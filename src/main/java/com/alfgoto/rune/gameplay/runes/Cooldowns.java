package com.alfgoto.rune.gameplay.runes;

/**
 * Shortens the cooldown of every Active Rune and click Trait (the Recharge Player Rune, D5, and any Trait that gives
 * {@link #EFFECT_ID}). The stacked reduction is clamped to {@link #MAX_PERCENT}, so no source can bring a cooldown
 * to 0. It is applied by {@link CooldownService} when a cooldown starts.
 */
public final class Cooldowns {

    /** The effect id of the cooldown reduction, in percent. */
    public static final String EFFECT_ID = "cooldown_reduction";

    /** The most a cooldown can be shortened, in percent. */
    public static final double MAX_PERCENT = 60;

    private Cooldowns() {}

    /** {@code seconds} shortened by {@code percent}, which is kept between 0 and {@link #MAX_PERCENT}. */
    public static double reduce(double seconds, double percent) {
        double clamped = Math.max(0, Math.min(MAX_PERCENT, percent));
        return seconds * (1 - clamped / 100);
    }
}
