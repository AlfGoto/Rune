package com.alfgoto.rune.gameplay.woodcutting;

/** The effect id of the Elder Axe self-repair Trait and its pure rule, with no Bukkit in them so they can be tested. */
public final class AxeTraits {

    /** Elder Axe: self-repair under leaves while held. The binding value is the durability repaired per second. */
    public static final String LEAF_SELF_REPAIR = "leaf_self_repair";

    private AxeTraits() {}

    /** The damage left after repairing {@code amount} durability: never below 0 (a full tool). */
    public static int repairedDamage(int damage, int amount) {
        return Math.max(0, damage - Math.max(0, amount));
    }
}
