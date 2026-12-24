package com.alfgoto.rune.gameplay.runes;

import com.alfgoto.rune.text.Rarity;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.random.RandomGenerator;

/**
 * The Transmutation rule (D22, D23), pure (no Bukkit): 3 different Runes of the same Rarity become 1 random
 * other Rune of that Rarity, at the lowest Rank of the 3 (capped at the result's Max Rank).
 * Cursed Runes never go in and never come out.
 * Pass {@link RuneRegistry#obtainable()} as the pool: it never holds test Runes.
 */
public final class Transmutation {

    /** How many Runes go in. */
    public static final int INPUTS = 3;

    /** The part of a Rune the rule needs. */
    public record Entry(String id, Rarity rarity, OptionalInt maxRank) {

        public Entry {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(rarity, "rarity");
            Objects.requireNonNull(maxRank, "maxRank");
        }

        public static Entry of(Rune rune) {
            return new Entry(rune.id(), rune.rarity(), rune.maxRank());
        }
    }

    /** One Rune put in, at its Rank. */
    public record Input(Entry rune, int rank) {

        public Input {
            Objects.requireNonNull(rune, "rune");
            if (rank < 1) {
                throw new IllegalArgumentException("Rank starts at 1, got " + rank);
            }
        }
    }

    /** The Rune that comes out. */
    public record Result(Entry rune, int rank) {}

    private Transmutation() {}

    /** True if these are 3 different Runes of one Rarity, not Cursed. */
    public static boolean isValid(List<Input> inputs) {
        if (inputs == null || inputs.size() != INPUTS) {
            return false;
        }
        Rarity rarity = inputs.get(0).rune().rarity();
        if (rarity.isCursed()) {
            return false;
        }
        HashSet<String> ids = new HashSet<>();
        for (Input input : inputs) {
            if (input.rune().rarity() != rarity || !ids.add(input.rune().id())) {
                return false;
            }
        }
        return true;
    }

    /**
     * The result, or empty if the inputs are not valid or no other Rune of that Rarity is in the pool.
     *
     * @param pool the Runes that may come out (use {@code RuneRegistry.obtainable()})
     */
    public static Optional<Result> transmute(List<Input> inputs, List<Entry> pool, RandomGenerator random) {
        if (!isValid(inputs)) {
            return Optional.empty();
        }
        Rarity rarity = inputs.get(0).rune().rarity();
        List<String> used = inputs.stream().map(input -> input.rune().id()).toList();
        List<Entry> candidates = pool.stream()
                .filter(entry -> entry.rarity() == rarity && !used.contains(entry.id()))
                .toList();
        if (candidates.isEmpty()) {
            return Optional.empty();
        }
        Entry picked = candidates.get(random.nextInt(candidates.size()));
        int lowest = inputs.stream().mapToInt(Input::rank).min().orElseThrow();
        int rank = picked.maxRank().isPresent() ? Math.min(lowest, picked.maxRank().getAsInt()) : lowest;
        return Optional.of(new Result(picked, rank));
    }
}
