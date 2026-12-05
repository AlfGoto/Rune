package com.alfgoto.rune.gameplay.finds;

/** The effect ids of the Vein armor Traits. Values are percents, scaled by the vein Scale. */
public final class VeinRules {

    /** Helmet: breaking speed on shovel blocks. */
    public static final String DIG_SPEED = "vein_dig_speed";
    /** Chestplate: damage taken. */
    public static final String DAMAGE_REDUCTION = "vein_damage_reduction";
    /** Leggings: movement speed. */
    public static final String MOVE_SPEED = "vein_move_speed";
    /** Boots: jump strength. */
    public static final String JUMP = "vein_jump";
    /** Boots: fall damage taken. */
    public static final String FALL_REDUCTION = "vein_fall_reduction";

    private VeinRules() {}

    public static boolean isVeinEffect(String effectId) {
        return effectId.startsWith("vein_");
    }
}
