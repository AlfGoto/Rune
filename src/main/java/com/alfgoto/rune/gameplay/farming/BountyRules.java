package com.alfgoto.rune.gameplay.farming;

/** The effect ids of the Bounty armor Traits. Values are percents, scaled by the bounty Scale. */
public final class BountyRules {

    /** Helmet: chance of one extra drop on a harvested crop. */
    public static final String EXTRA_DROP = "bounty_extra_drop";
    /** Chestplate: damage taken. */
    public static final String DAMAGE_REDUCTION = "bounty_damage_reduction";
    /** Leggings: movement speed. */
    public static final String MOVE_SPEED = "bounty_move_speed";
    /** Boots: jump strength. */
    public static final String JUMP = "bounty_jump";
    /** Boots: fall damage taken. */
    public static final String FALL_REDUCTION = "bounty_fall_reduction";

    private BountyRules() {}

    public static boolean isBountyEffect(String effectId) {
        return effectId.startsWith("bounty_");
    }
}
