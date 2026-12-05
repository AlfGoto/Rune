package com.alfgoto.rune.gameplay.runes;

import org.bukkit.inventory.ItemStack;

/**
 * Shortens the cooldown of a tool's active skills (the Recharge Rune and any Trait that gives
 * {@link #EFFECT_ID}). The stacked reduction is clamped to {@link #MAX_PERCENT}, so no source can bring a cooldown
 * to 0. It is applied when a cooldown starts, with the Loadout of that moment.
 */
public final class Cooldowns {

    /** The effect id of the cooldown reduction, in percent. */
    public static final String EFFECT_ID = "cooldown_reduction";

    /** The most a cooldown can be shortened, in percent. */
    public static final double MAX_PERCENT = 90;

    private Cooldowns() {}

    /** {@code seconds} shortened by {@code percent}, which is kept between 0 and {@link #MAX_PERCENT}. */
    public static double reduce(double seconds, double percent) {
        double clamped = Math.max(0, Math.min(MAX_PERCENT, percent));
        return seconds * (1 - clamped / 100);
    }

    /** {@code seconds} shortened by the cooldown reduction installed on {@code tool}. */
    public static double reduced(double seconds, ToolLoadout loadout, ItemStack tool) {
        return reduce(seconds, loadout.total(tool, EFFECT_ID));
    }
}
