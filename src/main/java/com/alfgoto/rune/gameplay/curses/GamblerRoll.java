package com.alfgoto.rune.gameplay.curses;

import java.util.random.RandomGenerator;

/**
 * The Gambler dice (docs/cursed-runes.md, "Gambler"): each hit draws a damage factor from x0 up to the maximum, evenly,
 * and some hits do nothing at all. Pure maths: the listener passes the random source, so tests can seed it.
 */
public final class GamblerRoll {

    /** Max factor and % of hits that do nothing, at Rank 1, and what each Rank above adds. */
    public record Numbers(double max, double maxPerRank, double miss, double missPerRank) {

        /** The highest factor at {@code rank} (x3, x4, x5); 1 without the Rune. */
        public double maxAt(int rank) {
            return rank < 1 ? 1 : max + maxPerRank * (rank - 1);
        }

        /** The % of hits that do nothing at {@code rank}; 0 without the Rune. */
        public double missAt(int rank) {
            return rank < 1 ? 0 : Math.min(100, miss + missPerRank * (rank - 1));
        }
    }

    /** What a roll gave: the factor on the damage, and where it sits between 0 and the maximum (0 to 1). */
    public record Result(double factor, double luck, boolean miss) {}

    private GamblerRoll() {}

    /** One hit at {@code rank}. A miss is a factor of 0 and a luck of 0. */
    public static Result roll(Numbers numbers, int rank, RandomGenerator random) {
        if (rank < 1) {
            return new Result(1, 1, false);
        }
        if (random.nextDouble() * 100 < numbers.missAt(rank)) {
            return new Result(0, 0, true);
        }
        double luck = random.nextDouble();
        return new Result(luck * numbers.maxAt(rank), luck, false);
    }
}
