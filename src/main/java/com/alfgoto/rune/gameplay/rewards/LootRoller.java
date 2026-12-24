package com.alfgoto.rune.gameplay.rewards;

import com.alfgoto.rune.foundations.config.RuneConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * Rolls a loot table. Pure: it returns the {@link Drop}s and gives nothing.
 *
 * <p>The weight of an entry is {@code base weight × (boost × (1 + luck)) ^ (entry Rarity index)}, where the boost
 * is {@code rewards.rarity-boost} for the source Rarity, the luck is {@link RollContext#luck} and Common = 0 …
 * Legendary = 4. An entry that is not {@link Reward#available available} weighs 0. The source Rarity also sets how
 * many times the table is rolled ({@code rewards.rolls-by-rarity}).
 *
 * <p>Cursed is apart: a Cursed source rolls once, only Cursed entries, at their base weight. A Cursed entry weighs
 * 0 for any other source.
 */
public final class LootRoller {

    private final RuneConfig config;

    public LootRoller(RuneConfig config) {
        this.config = config;
    }

    /** How many times a source of this context's Rarity rolls the table. */
    public int rolls(RollContext context) {
        if (context.rarity().isCursed()) {
            return 1;
        }
        return config.rewardsRollsByRarity().get(context.rarity().ordinal());
    }

    /** The weight of {@code entry} in this context. 0 when its reward is not available. */
    public double weight(LootTable.Entry entry, RollContext context) {
        if (!entry.reward().available(context)) {
            return 0;
        }
        if (context.rarity().isCursed() || entry.rarity().isCursed()) {
            return context.rarity() == entry.rarity() ? entry.baseWeight() : 0;
        }
        double boost = config.rewardsRarityBoost().get(context.rarity().ordinal());
        return entry.baseWeight() * Math.pow(boost * (1 + context.luck()), entry.rarity().ordinal());
    }

    /** Rolls the table once per {@link #rolls}. A roll with no available entry gives nothing. */
    public List<Drop> roll(LootTable table, RollContext context, RandomGenerator random) {
        List<Drop> drops = new ArrayList<>();
        for (int i = 0, n = rolls(context); i < n; i++) {
            rollOne(table, context, random).ifPresent(drops::add);
        }
        return drops;
    }

    /** One roll of the table, whatever {@link #rolls} says (a fishing catch). Empty when no entry is available. */
    public Optional<Drop> rollOne(LootTable table, RollContext context, RandomGenerator random) {
        List<LootTable.Entry> entries = table.entries();
        double[] weights = new double[entries.size()];
        double total = 0;
        for (int i = 0; i < weights.length; i++) {
            weights[i] = weight(entries.get(i), context);
            total += weights[i];
        }
        if (total <= 0) {
            return Optional.empty();
        }
        double point = random.nextDouble() * total;
        int chosen = -1;
        for (int i = 0; i < weights.length; i++) {
            if (weights[i] <= 0) {
                continue;
            }
            chosen = i;
            point -= weights[i];
            if (point < 0) {
                break;
            }
        }
        return Optional.of(entries.get(chosen).reward().roll(context, random));
    }
}
