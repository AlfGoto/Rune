package com.alfgoto.rune.gameplay.crafting;

import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The rank-up rules: 3 identical Runes (same Rune, same Rank) become 1 Rune of the next Rank. It is free (no
 * vanilla XP). Pure rules, no inventory handling: {@link RankUpListener} puts them on the smithing table.
 */
public final class RankUp {

    /** Why three stacks cannot be ranked up. */
    public enum Refusal {
        /** At least one stack is empty or not a Rune: not a rank-up attempt at all. */
        NOT_RUNES,
        /** The Runes are not the same Rune at the same Rank. */
        DIFFERENT,
        /** The next Rank is not allowed by the Rune's Max Rank. */
        MAX_RANK
    }

    /** The outcome of {@link #plan}: a valid rank-up (refusal is null) or the reason it is refused. */
    public record Plan(@Nullable Rune rune, int fromRank, @Nullable Refusal refusal) {
        public boolean valid() {
            return refusal == null;
        }
    }

    private final RuneRegistry runes;

    public RankUp(RuneRegistry runes) {
        this.runes = runes;
    }

    /** Checks three stacks (the stacks themselves are not changed). */
    public Plan plan(ItemStack first, ItemStack second, ItemStack third) {
        Rune rune = null;
        int rank = 0;
        boolean different = false;
        for (ItemStack stack : new ItemStack[] {first, second, third}) {
            Rune found = stack == null || stack.isEmpty() ? null : runes.of(stack).orElse(null);
            if (found == null) {
                return new Plan(null, 0, Refusal.NOT_RUNES);
            }
            int foundRank = runes.rankOf(stack);
            if (rune == null) {
                rune = found;
                rank = foundRank;
            } else if (rune != found || rank != foundRank) {
                different = true;
            }
        }
        if (different) {
            return new Plan(null, 0, Refusal.DIFFERENT);
        }
        if (!rune.allowsRank(rank + 1)) {
            return new Plan(rune, rank, Refusal.MAX_RANK);
        }
        return new Plan(rune, rank, null);
    }

    /** The clean Rune the player receives. */
    public ItemStack result(Plan plan) {
        return runes.create(plan.rune(), plan.fromRank() + 1);
    }

    /** The result as shown in the output slot: the plain result Rune. */
    public ItemStack preview(Plan plan) {
        return result(plan);
    }
}
