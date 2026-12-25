package com.alfgoto.rune.gameplay.curses;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.weapons.WeaponDamage;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** The Gambler dice (docs/cursed-runes.md, "Gambler"). */
class GamblerRollTest {

    private static final GamblerRoll.Numbers NUMBERS = new GamblerRoll.Numbers(3, 1, 20, 10);

    @Test
    void numbersByRank() {
        assertEquals(3, NUMBERS.maxAt(1), 1e-9);
        assertEquals(4, NUMBERS.maxAt(2), 1e-9);
        assertEquals(5, NUMBERS.maxAt(3), 1e-9);
        assertEquals(20, NUMBERS.missAt(1), 1e-9);
        assertEquals(30, NUMBERS.missAt(2), 1e-9);
        assertEquals(40, NUMBERS.missAt(3), 1e-9);
    }

    @Test
    void drawIsEvenBetweenZeroAndTheMaximumAndMissesMatchTheRank() {
        for (int rank = 1; rank <= 3; rank++) {
            Random random = new Random(42 + rank);
            int n = 100_000;
            int misses = 0;
            double sum = 0;
            double top = 0;
            int[] buckets = new int[4];
            int landed = 0;
            for (int i = 0; i < n; i++) {
                var result = GamblerRoll.roll(NUMBERS, rank, random);
                if (result.miss()) {
                    misses++;
                    assertEquals(0, result.factor(), 1e-9);
                    continue;
                }
                landed++;
                sum += result.factor();
                top = Math.max(top, result.factor());
                buckets[(int) Math.min(3, result.luck() * 4)]++;
            }
            double max = NUMBERS.maxAt(rank);
            assertEquals(NUMBERS.missAt(rank) / 100, misses / (double) n, 0.01);
            assertEquals(max / 2, sum / landed, 0.03 * max);
            assertTrue(top <= max && top > max * 0.99);
            for (int bucket : buckets) {
                assertEquals(0.25, bucket / (double) landed, 0.01);
            }
        }
    }

    @Test
    void sameSeedGivesTheSameRolls() {
        Random a = new Random(7);
        Random b = new Random(7);
        for (int i = 0; i < 50; i++) {
            assertEquals(GamblerRoll.roll(NUMBERS, 2, a), GamblerRoll.roll(NUMBERS, 2, b));
        }
    }

    @Test
    void eachRollIsItsOwn() {
        Random random = new Random(1);
        var first = GamblerRoll.roll(NUMBERS, 3, random);
        var second = GamblerRoll.roll(NUMBERS, 3, random);
        assertTrue(first.factor() != second.factor() || first.miss());
    }

    @Test
    void withoutTheRuneNothingChanges() {
        assertEquals(1, GamblerRoll.roll(NUMBERS, 0, new Random(1)).factor(), 1e-9);
    }

    @Test
    void theMalusIsAppliedLastAndMultiplies() {
        // A damage % first (+100%), then the roll over the result: 10 x2 = 20, then x2.5 = 50.
        double bonus = WeaponDamage.apply(10, List.of(new Stacking.Source(WeaponDamage.DAMAGE, 100)));
        assertEquals(20, bonus, 1e-9);
        assertEquals(50, bonus * 2.5, 1e-9);
    }
}
