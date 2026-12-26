package com.alfgoto.rune.gameplay.greed;

/**
 * The numbers of the Greed Rune (Cursed): drops x2 / x3 / x4, wear x5 / x10 / x15 by Rank. No Bukkit in it, so it is
 * tested alone. The values come from "runes.greed" in the config.
 */
public record GreedRules(double drops, double dropsPerRank, double wear, double wearPerRank, double catchesPerRank) {

    /** Effect id of Greed: its value is the Rank. */
    public static final String ID = "greed";

    /** What drops are multiplied by at this Rank. 1 (no change) without the Rune. */
    public int dropFactor(int rank) {
        return rank <= 0 ? 1 : Math.max(1, (int) Math.round(drops + (rank - 1) * dropsPerRank));
    }

    /** What the wear is multiplied by at this Rank. 1 without the Rune. */
    public int wearFactor(int rank) {
        return rank <= 0 ? 1 : Math.max(1, (int) Math.round(wear + (rank - 1) * wearPerRank));
    }

    /** Catches of one reel-in after the first one: "catches-per-rank" for each Rank (1 = Rank 3 gives 3 more). */
    public int extraCatches(int rank) {
        return rank <= 0 ? 0 : Math.max(0, (int) Math.round(rank * catchesPerRank));
    }

    /** The stack amount after Greed. */
    public int multiply(int amount, int rank) {
        return amount * dropFactor(rank);
    }

    /** The durability a use costs after Greed. Called with what is left after Unbreaking. */
    public int wear(int damage, int rank) {
        return damage <= 0 ? damage : damage * wearFactor(rank);
    }
}
