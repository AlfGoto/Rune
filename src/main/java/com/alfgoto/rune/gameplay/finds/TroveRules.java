package com.alfgoto.rune.gameplay.finds;

/** The effect ids of the Trove armor Traits. Values are percents, scaled by the trove Scale. */
public final class TroveRules {

    /** Helmet: breaking speed on shovel blocks. */
    public static final String DIG_SPEED = "trove_dig_speed";
    /** Chestplate: damage taken. */
    public static final String DAMAGE_REDUCTION = "trove_damage_reduction";
    /** Leggings: movement speed. */
    public static final String MOVE_SPEED = "trove_move_speed";
    /** Boots: jump strength. */
    public static final String JUMP = "trove_jump";
    /** Boots: fall damage taken. */
    public static final String FALL_REDUCTION = "trove_fall_reduction";

    private TroveRules() {}

    public static boolean isTroveEffect(String effectId) {
        return effectId.startsWith("trove_");
    }
}
