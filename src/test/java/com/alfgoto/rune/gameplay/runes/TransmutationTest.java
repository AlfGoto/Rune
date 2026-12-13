package com.alfgoto.rune.gameplay.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.gameplay.runes.Transmutation.Entry;
import com.alfgoto.rune.gameplay.runes.Transmutation.Input;
import com.alfgoto.rune.text.Rarity;
import java.util.HashSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Random;
import org.junit.jupiter.api.Test;

class TransmutationTest {

    private static Entry rune(String id, Rarity rarity, int maxRank) {
        return new Entry(id, rarity, maxRank > 0 ? OptionalInt.of(maxRank) : OptionalInt.empty());
    }

    private static final Entry A = rune("a", Rarity.RARE, 0);
    private static final Entry B = rune("b", Rarity.RARE, 0);
    private static final Entry C = rune("c", Rarity.RARE, 0);
    private static final Entry D = rune("d", Rarity.RARE, 0);
    private static final Entry COMMON = rune("common", Rarity.COMMON, 0);

    private static List<Input> inputs(int rankA, int rankB, int rankC) {
        return List.of(new Input(A, rankA), new Input(B, rankB), new Input(C, rankC));
    }

    @Test
    void sameRarityRequired() {
        List<Input> mixed = List.of(new Input(A, 1), new Input(B, 1), new Input(COMMON, 1));
        assertFalse(Transmutation.isValid(mixed));
        assertTrue(Transmutation.transmute(mixed, List.of(D, COMMON), new Random(1)).isEmpty());
    }

    @Test
    void threeDifferentRequired() {
        List<Input> twice = List.of(new Input(A, 1), new Input(A, 2), new Input(B, 1));
        assertFalse(Transmutation.isValid(twice));
        assertTrue(Transmutation.transmute(twice, List.of(C, D), new Random(1)).isEmpty());
        assertFalse(Transmutation.isValid(List.of(new Input(A, 1), new Input(B, 1))));
        assertTrue(Transmutation.isValid(inputs(1, 1, 1)));
    }

    @Test
    void resultGetsLowestRank() {
        var result = Transmutation.transmute(inputs(3, 1, 5), List.of(D), new Random(1)).orElseThrow();
        assertEquals(1, result.rank());
        result = Transmutation.transmute(inputs(4, 6, 5), List.of(D), new Random(1)).orElseThrow();
        assertEquals(4, result.rank());
    }

    @Test
    void rankIsCappedAtMaxRank() {
        Entry capped = rune("capped", Rarity.RARE, 2);
        var result = Transmutation.transmute(inputs(5, 6, 7), List.of(capped), new Random(1)).orElseThrow();
        assertEquals(2, result.rank());
    }

    @Test
    void neverAnInput() {
        List<Entry> pool = List.of(A, B, C, D);
        for (int seed = 0; seed < 200; seed++) {
            var result = Transmutation.transmute(inputs(1, 1, 1), pool, new Random(seed)).orElseThrow();
            assertEquals("d", result.rune().id());
        }
    }

    @Test
    void noCandidateGivesNothing() {
        assertTrue(Transmutation.transmute(inputs(1, 1, 1), List.of(A, B, C, COMMON), new Random(1))
                .isEmpty());
    }

    @Test
    void onlyThePoolIsUsedSoTestRunesNeverComeOut() {
        // The caller passes RuneRegistry.obtainable(), which drops test Runes. A test Rune left out of the pool
        // is never a result, even when it has the right Rarity.
        Entry testRune = rune("test_rune", Rarity.RARE, 0);
        List<Entry> obtainable = List.of(D);
        for (int seed = 0; seed < 100; seed++) {
            var result = Transmutation.transmute(inputs(1, 1, 1), obtainable, new Random(seed))
                    .orElseThrow();
            assertFalse(result.rune().equals(testRune));
        }
    }

    @Test
    void everyCandidateCanBePicked() {
        List<Entry> pool = List.of(D, rune("e", Rarity.RARE, 0), rune("f", Rarity.RARE, 0));
        var seen = new HashSet<String>();
        for (int seed = 0; seed < 200; seed++) {
            seen.add(Transmutation.transmute(inputs(1, 1, 1), pool, new Random(seed))
                    .orElseThrow()
                    .rune()
                    .id());
        }
        assertEquals(3, seen.size());
    }
}
