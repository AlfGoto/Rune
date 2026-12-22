package com.alfgoto.rune.gameplay.rewards;

import com.alfgoto.rune.text.Rarity;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * What a roll knows: who it is for, the source Rarity (a Rune Cache's Rarity or a Quest Tier) and
 * optionally a Job (a Cache dropped by a Job leans towards that Job's Runes).
 * The Job is an id, so Rewards does not import Jobs.
 *
 * <p>{@code luck} shifts the Rarity odds towards the rarer entries ({@code 0.5} = +50%, see {@link LootRoller#weight}).
 */
public record RollContext(UUID player, Rarity rarity, @Nullable String jobId, boolean quest, double luck) {

    public RollContext {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(rarity, "rarity");
        if (!Double.isFinite(luck) || luck < 0) {
            throw new IllegalArgumentException("Luck must be 0 or more, got " + luck);
        }
    }

    /** A context with no luck. */
    public RollContext(UUID player, Rarity rarity, @Nullable String jobId, boolean quest) {
        this(player, rarity, jobId, quest, 0);
    }

    /** A context that is not a Quest roll (a Cache, a command). */
    public RollContext(UUID player, Rarity rarity, @Nullable String jobId) {
        this(player, rarity, jobId, false);
    }

    /** A context with no Job. */
    public static RollContext of(UUID player, Rarity rarity) {
        return new RollContext(player, rarity, null, false);
    }

    /** A Quest reward roll: {@code quest} is true, so Quest-only entries (docs/jobs/woodcutting.md) are available. */
    public static RollContext quest(UUID player, Rarity tier, String jobId) {
        return new RollContext(player, tier, jobId, true);
    }

    /** The same context with this much luck. */
    public RollContext withLuck(double luck) {
        return new RollContext(player, rarity, jobId, quest, luck);
    }

    public Optional<String> job() {
        return Optional.ofNullable(jobId);
    }
}
