package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.effects.Stacking;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Infinity maths (docs/jobs/combat-archery.md, "Infinity"): the chance that a shot does not use its arrow. The chance
 * is a normal stacked effect (Rank N = N x 25%), clamped to 100% here. Pure; {@link InfinityListener} applies it.
 */
public final class Infinity {

    /** Effect id of the Infinity Rune. */
    public static final String EFFECT = "infinity";

    private Infinity() {}

    /** Chance (0 to 1) that a shot keeps its arrow, from the stacked effect total in percent. */
    public static double chance(List<Stacking.Source> sources) {
        return Math.max(0, Math.min(1, Stacking.total(EFFECT, sources) / 100.0));
    }

    /** Rolls once: true = this arrow is saved. */
    public static boolean saved(List<Stacking.Source> sources, RandomGenerator random) {
        double chance = chance(sources);
        return chance >= 1 || (chance > 0 && random.nextDouble() < chance);
    }
}
