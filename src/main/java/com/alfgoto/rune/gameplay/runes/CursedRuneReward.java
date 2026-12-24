package com.alfgoto.rune.gameplay.runes;

import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.gameplay.rewards.Drop;
import com.alfgoto.rune.gameplay.rewards.Reward;
import com.alfgoto.rune.gameplay.rewards.RollContext;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * One Cursed Rune, Rank 1: the only thing a Cursed Cache gives. Any Job. The pool is {@link RuneRegistry#cursed()};
 * a Rune drops as often as its weight ({@code rune-drops.weights}).
 */
public final class CursedRuneReward implements Reward {

    private final RuneRegistry runes;
    private final RuneConfig config;

    public CursedRuneReward(RuneRegistry runes, RuneConfig config) {
        this.runes = runes;
        this.config = config;
    }

    @Override
    public boolean available(RollContext context) {
        return !runes.cursed().isEmpty();
    }

    @Override
    public Drop roll(RollContext context, RandomGenerator random) {
        List<Rune> pool = runes.cursed();
        double total = pool.stream().mapToDouble(rune -> config.runeDrops().weight(rune.id())).sum();
        double at = random.nextDouble() * total;
        for (Rune rune : pool) {
            at -= config.runeDrops().weight(rune.id());
            if (at < 0) {
                return new RuneReward.RuneDrop(runes, rune);
            }
        }
        return new RuneReward.RuneDrop(runes, pool.getLast());
    }
}
