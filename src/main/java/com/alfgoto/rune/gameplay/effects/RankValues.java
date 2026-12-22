package com.alfgoto.rune.gameplay.effects;

import java.util.OptionalInt;

/**
 * A value that grows with Rank: {@code base + perRank * (rank - 1)}. Ranks start at 1.
 *
 * <p>Example: base 5, perRank 5 gives 5, 10, 15, ... A Rune can have a Max Rank. With no Max Rank the
 * value keeps growing without limit.
 *
 * <p>The Max Rank is checked when the Rune is ranked up, with {@link #allows}. {@link #at} never throws for
 * a Rank above the Max Rank: it returns the value of the Max Rank, so a Bukkit listener cannot fail on it.
 */
public final class RankValues {

    private final double base;
    private final double perRank;
    private final int maxRank; // 0 = no Max Rank
    private final double ratio; // 0 = linear; otherwise the value is multiplied by this each Rank
    private double first = Double.NaN; // NaN = none; otherwise the value of Rank 1 (Rank 2 starts the linear part)
    private double[] table; // null = none; otherwise the value of each Rank

    private RankValues(double base, double perRank, int maxRank, double ratio) {
        this.base = base;
        this.perRank = perRank;
        this.maxRank = maxRank;
        this.ratio = ratio;
    }

    /** A value multiplied by {@code ratio} each Rank: base, base x ratio, base x ratio^2... (e.g. 8, 16, 32). */
    public static RankValues multiplied(double base, double ratio, int maxRank) {
        if (maxRank < 1) {
            throw new IllegalArgumentException("Max Rank must be at least 1, got " + maxRank);
        }
        if (!Double.isFinite(base) || !Double.isFinite(ratio) || ratio <= 0) {
            throw new IllegalArgumentException("Base must be finite and the ratio a positive number");
        }
        return new RankValues(base, 0, maxRank, ratio);
    }

    /** One value per Rank, when they follow no rule (600, 480, 360, 300). The Max Rank is how many there are. */
    public static RankValues listed(double... values) {
        if (values.length == 0) {
            throw new IllegalArgumentException("A list of values needs at least one");
        }
        for (double value : values) {
            if (!Double.isFinite(value)) {
                throw new IllegalArgumentException("Values must be finite numbers");
            }
        }
        RankValues listed = create(values[0], 0, values.length);
        listed.table = values.clone();
        return listed;
    }

    /**
     * Rank 1 is {@code first}, Rank 2 is {@code second}, then {@code perRank} is added each Rank. No Max Rank.
     * Example: 5, 6, 8, 10, 12... is {@code firstThen(5, 6, 2)}.
     */
    public static RankValues firstThen(double first, double second, double perRank) {
        if (!Double.isFinite(first)) {
            throw new IllegalArgumentException("First value must be a finite number");
        }
        RankValues values = create(second, perRank, 0);
        values.first = first;
        return values;
    }

    /** Starts at {@code base} on Rank 1 and adds {@code perRank} each Rank. No Max Rank. */
    public static RankValues of(double base, double perRank) {
        return create(base, perRank, 0);
    }

    /** Same as {@link #of(double, double)} with a Max Rank (at least 1). */
    public static RankValues of(double base, double perRank, int maxRank) {
        if (maxRank < 1) {
            throw new IllegalArgumentException("Max Rank must be at least 1, got " + maxRank);
        }
        return create(base, perRank, maxRank);
    }

    private static RankValues create(double base, double perRank, int maxRank) {
        if (!Double.isFinite(base) || !Double.isFinite(perRank)) {
            throw new IllegalArgumentException("Base and growth per Rank must be finite numbers");
        }
        return new RankValues(base, perRank, maxRank, 0);
    }

    public double base() {
        return base;
    }

    public double perRank() {
        return perRank;
    }

    /** The Max Rank, or empty if the Rune has none. */
    public OptionalInt maxRank() {
        return maxRank == 0 ? OptionalInt.empty() : OptionalInt.of(maxRank);
    }

    /** True if {@code rank} is a valid Rank: at least 1 and not above the Max Rank. Use it when ranking up. */
    public boolean allows(int rank) {
        return rank >= 1 && (maxRank == 0 || rank <= maxRank);
    }

    /** The value at {@code rank}. A Rank above the Max Rank gives the value of the Max Rank. */
    public double at(int rank) {
        if (rank < 1) {
            throw new IllegalArgumentException("Rank starts at 1, got " + rank);
        }
        int effective = maxRank == 0 ? rank : Math.min(rank, maxRank);
        if (table != null) {
            return table[effective - 1];
        }
        if (!Double.isNaN(first)) {
            return effective == 1 ? first : base + perRank * (effective - 2);
        }
        return ratio > 0 ? base * Math.pow(ratio, effective - 1) : base + perRank * (effective - 1);
    }

    @Override
    public String toString() {
        return "RankValues[base=" + base + ", perRank=" + perRank
                + (maxRank == 0 ? "" : ", maxRank=" + maxRank) + "]";
    }
}
