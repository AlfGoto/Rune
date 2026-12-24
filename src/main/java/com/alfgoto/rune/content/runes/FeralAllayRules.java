package com.alfgoto.rune.content.runes;

/** The pure rules of Feral Allay: how fast, and how hard the bite on the player is. No Bukkit. */
final class FeralAllayRules {

    private FeralAllayRules() {}

    /** Allay speed factor at {@code rank}: {@code base} at Rank 1, {@code perRank} more each Rank (x2 / x3 / x4). */
    static double speedFactor(int rank, double base, double perRank) {
        return rank <= 0 ? 1 : base + perRank * (rank - 1);
    }

    /** Health points the bite on the player takes at {@code rank} ({@code hearts} hearts at Rank 1, then more). */
    static double biteOnPlayer(int rank, double hearts, double heartsPerRank) {
        return rank <= 0 ? 0 : 2 * (hearts + heartsPerRank * (rank - 1));
    }

    /** The bite never kills: at most {@code health - 1}, and none when the player has 1 health or less. */
    static double neverDeadly(double bite, double health) {
        return Math.max(0, Math.min(bite, health - 1));
    }

    /** True when the roll ({@code 0 <= roll < 1}) is a bite on the player. */
    static boolean bites(double roll, double chance) {
        return roll < chance;
    }
}
