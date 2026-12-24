package com.alfgoto.rune.gameplay.runes;

import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.gameplay.items.GiveSubcommand;
import com.alfgoto.rune.gameplay.rewards.Drop;
import com.alfgoto.rune.gameplay.rewards.Reward;
import com.alfgoto.rune.gameplay.rewards.RollContext;
import com.alfgoto.rune.text.Rarity;
import java.util.List;
import java.util.random.RandomGenerator;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * One Rune of a given Rarity (Rank 1).
 *
 * <p>With a Job in the context, it picks that Job's Runes with the chance {@code rewards.job-bias},
 * otherwise general Runes. A Rune belongs to the Job its definition names and to the Jobs config
 * {@code rune-drops.jobs} lists it under. The pools: {@link #pool}. A Rune drops as often as its weight
 * ({@code rune-drops.weights}). No Rune of that Rarity at all: it steps down one Rarity and tries again.
 * If it finds nothing at all, it is not available. Test Runes ({@link Rune#isTest()}) are never picked.
 *
 * <p>{@link #anyJob} ignores Jobs: every obtainable Rune of the Rarity can come (fishing).
 */
public final class RuneReward implements Reward {

    private final RuneRegistry runes;
    private final RuneConfig config;
    private final Rarity rarity;
    private final boolean anyJob;

    public RuneReward(RuneRegistry runes, RuneConfig config, Rarity rarity) {
        this(runes, config, rarity, false);
    }

    private RuneReward(RuneRegistry runes, RuneConfig config, Rarity rarity, boolean anyJob) {
        if (rarity.isCursed()) {
            throw new IllegalArgumentException("A Cursed Rune only comes from a Cursed Cache: use CursedRuneReward");
        }
        this.runes = runes;
        this.config = config;
        this.rarity = rarity;
        this.anyJob = anyJob;
    }

    /** A Rune of this Rarity, whatever its Job, with the same step down when there is none. */
    public static RuneReward anyJob(RuneRegistry runes, RuneConfig config, Rarity rarity) {
        return new RuneReward(runes, config, rarity, true);
    }

    /** The Rarity of the Rune this reward gives. */
    public Rarity rarity() {
        return rarity;
    }

    @Override
    public boolean available(RollContext context) {
        for (Rarity r = rarity; r != null; r = lower(r)) {
            if (!pool(r, context.jobId(), true).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public Drop roll(RollContext context, RandomGenerator random) {
        boolean wantJob = !anyJob && context.jobId() != null && random.nextDouble() < config.rewardsJobBias();
        for (Rarity r = rarity; r != null; r = lower(r)) {
            List<Rune> pool = pool(r, context.jobId(), wantJob);
            if (!pool.isEmpty()) {
                return new RuneDrop(runes, pick(config, pool, random));
            }
        }
        throw new IllegalStateException("No Rune of Rarity " + rarity + " or lower. available() was false.");
    }

    /**
     * The Runes a roll of this Rarity can give. With a Job: its Runes or the general ones ({@code wantJob}), the other
     * pool when that one is empty, then the Runes config links to other Jobs. Without a Job: every Rune that names no
     * Job in code.
     */
    private List<Rune> pool(Rarity r, @Nullable String jobId, boolean wantJob) {
        List<Rune> all = runes.obtainable().stream().filter(rune -> rune.rarity() == r).toList();
        if (anyJob) {
            return all;
        }
        List<Rune> noJobInCode = all.stream().filter(rune -> rune.job().isEmpty()).toList();
        if (jobId == null) {
            return noJobInCode;
        }
        List<Rune> job = all.stream()
                .filter(rune -> rune.job().filter(own -> own.id().equals(jobId)).isPresent()
                        || config.runeDrops().jobs(rune.id()).contains(jobId))
                .toList();
        List<Rune> general = noJobInCode.stream()
                .filter(rune -> config.runeDrops().jobs(rune.id()).isEmpty())
                .toList();
        List<Rune> wanted = wantJob ? job : general;
        List<Rune> other = wantJob ? general : job;
        // Both empty: a Legendary Fishing Cache (Milestone) has no Fishing and no general Legendary Rune.
        return !wanted.isEmpty() ? wanted : !other.isEmpty() ? other : noJobInCode;
    }

    /** One Rune of the pool, by drop weight. Also how {@link CursedRuneReward} picks. */
    static Rune pick(RuneConfig config, List<Rune> pool, RandomGenerator random) {
        double total = pool.stream()
                .mapToDouble(rune -> config.runeDrops().weight(rune.id()))
                .sum();
        double at = random.nextDouble() * total;
        for (Rune rune : pool) {
            at -= config.runeDrops().weight(rune.id());
            if (at < 0) {
                return rune;
            }
        }
        return pool.getLast();
    }

    private static Rarity lower(Rarity r) {
        return r.ordinal() == 0 ? null : Rarity.normal().get(r.ordinal() - 1);
    }

    /** One Rank 1 Rune as a Drop. Also what {@link CursedRuneReward} gives. */
    record RuneDrop(RuneRegistry runes, Rune rune) implements Drop {

        @Override
        public Component describe() {
            return Component.translatable(rune.item().translationKey(), rune.item().fallbackName())
                    .color(rune.rarity().color());
        }

        @Override
        public Rarity rarity() {
            return rune.rarity();
        }

        @Override
        public ItemStack icon() {
            return runes.create(rune, 1);
        }

        @Override
        public void give(Player player) {
            GiveSubcommand.give(player, runes.create(rune, 1));
        }
    }
}
