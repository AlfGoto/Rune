package com.alfgoto.rune.gameplay.finds;

import java.util.UUID;

/**
 * The one place a Find roll is decided. The roll is a stable hash of the block (world, position) and the Find id,
 * never a random number, so it can be peeked at without breaking the block (the Dowser's Shovel) and digging the
 * same natural position twice gives the same answer.
 */
public final class FindRoll {

    private FindRoll() {}

    /** The roll of this block for this Find, from 0 (inclusive) to 1 (exclusive). Same input, same output. */
    public static double value(UUID world, int x, int y, int z, String findId) {
        long h = mix(world.getMostSignificantBits() ^ mix(world.getLeastSignificantBits()));
        h = mix(h ^ x);
        h = mix(h ^ y);
        h = mix(h ^ z);
        h = mix(h ^ findId.hashCode()); // String.hashCode is specified, so it is the same on every JVM
        return (h >>> 11) * 0x1.0p-53;
    }

    /** The chance after the multipliers: Traits and Runes ({@code find_chance}) and the Area rule. Never below 0. */
    public static double chance(double base, double findChanceMultiplier, double areaMultiplier) {
        return Math.max(0, base * findChanceMultiplier * areaMultiplier);
    }

    /** True when the block drops the Find: its stable roll is under the chance. */
    public static boolean drops(UUID world, int x, int y, int z, String findId, double chance) {
        return value(world, x, y, z, findId) < chance;
    }

    /** SplitMix64 finalizer: spreads every input bit over the result. */
    private static long mix(long z) {
        z += 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
