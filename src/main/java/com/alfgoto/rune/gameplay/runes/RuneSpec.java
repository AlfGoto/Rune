package com.alfgoto.rune.gameplay.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectRegistry;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.RankValues;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.function.Function;
import org.bukkit.Material;
import org.jspecify.annotations.Nullable;

/**
 * The one way to build a Rune from config (audit F11). It reads {@code runes.<id>} (base, per-rank, max-rank
 * optional), registers the Effect and the Rune, and checks the config once. A missing number logs one error and
 * the Rune is not registered.
 *
 * <p>Passive Runes are named values (D45): the system that needs the value reads it by the effect id. Only an
 * Active Rune has a Trigger and Conditions ({@link #active}).
 *
 * <pre>{@code
 * RuneSpec.configured(ctx, "fortune").rarity(Rarity.UNCOMMON).fits(diggers).register();
 * }</pre>
 */
public final class RuneSpec {

    private final RuneContext ctx;
    private final String id;
    private String effectId;
    private @Nullable Rarity rarity;
    private @Nullable Set<Fit> fits;
    private boolean maxRankRequired = true;
    private boolean ratio;
    private final List<String> describeKeys = new ArrayList<>();
    private @Nullable Long capacityCost;
    private RuneLook look = RuneLook.STANDARD;
    private @Nullable Job job;
    private @Nullable Function<Effect.Builder<RuneClickEvent>, Effect<RuneClickEvent>> active;

    private RuneSpec(RuneContext ctx, String id) {
        this.ctx = Objects.requireNonNull(ctx, "ctx");
        this.id = Objects.requireNonNull(id, "id");
        this.effectId = id;
    }

    /** Starts a Rune whose numbers are in config {@code runes.<id>}. The model is the Rune id. */
    public static RuneSpec configured(RuneContext ctx, String id) {
        return new RuneSpec(ctx, id);
    }

    /** The Effect id when it differs from the Rune id (a shared value id, e.g. {@code cooldown_reduction}). */
    public RuneSpec effectId(String effectId) {
        this.effectId = Objects.requireNonNull(effectId, "effectId");
        return this;
    }

    public RuneSpec rarity(Rarity rarity) {
        this.rarity = Objects.requireNonNull(rarity, "rarity");
        return this;
    }

    public RuneSpec fits(Set<Fit> fits) {
        this.fits = Set.copyOf(fits);
        return this;
    }

    /** The Max Rank is optional in config: without {@code max-rank} the Rune has no Max Rank. */
    public RuneSpec maxRankOptional() {
        this.maxRankRequired = false;
        return this;
    }

    /** The value is {@code base} times config {@code ratio} each Rank (e.g. 8 / 16 / 32), not base + per-rank. */
    public RuneSpec ratio() {
        this.ratio = true;
        return this;
    }

    /** Extra config numbers {@code runes.<id>.<key>} the description shows as {@code {key}}. */
    public RuneSpec describe(String... configKeys) {
        describeKeys.addAll(List.of(configKeys));
        return this;
    }

    /** A fixed Capacity Cost for every Rank (D27), read through {@link RuneRegistry#capacityCost}. */
    public RuneSpec capacityCost(long cost) {
        this.capacityCost = cost;
        return this;
    }

    /** The look of the Rune (D36 hook). */
    public RuneSpec look(RuneLook look) {
        this.look = Objects.requireNonNull(look, "look");
        return this;
    }

    /** The Job of the Rune: a Cache of that Job leans towards it. */
    public RuneSpec job(Job job) {
        this.job = job;
        return this;
    }

    /**
     * Makes an Active Rune. {@code effect} gets a click Effect builder with the Rune's effect id and adds its
     * Conditions and action. The cooldown (seconds) is config {@code runes.<id>.cooldown}.
     */
    public RuneSpec active(Function<Effect.Builder<RuneClickEvent>, Effect<RuneClickEvent>> effect) {
        this.active = Objects.requireNonNull(effect, "effect");
        return this;
    }

    /** Checks the config, registers the Effect and the Rune. Empty (and an error logged) if the config is incomplete. */
    public Optional<Rune> register() {
        Rarity rarity = Objects.requireNonNull(this.rarity, "rarity of " + id);
        Set<Fit> fits = Objects.requireNonNull(this.fits, "fits of " + id);
        var config = ctx.config();
        OptionalDouble base = config.runeNumber(id, "base");
        OptionalDouble second = config.runeNumber(id, ratio ? "ratio" : "per-rank");
        OptionalDouble maxRank = config.runeNumber(id, "max-rank");
        OptionalDouble cooldown = active == null ? OptionalDouble.empty() : config.runeNumber(id, "cooldown");
        boolean bad = base.isEmpty()
                || second.isEmpty()
                || (ratio && second.getAsDouble() <= 0)
                || (maxRankRequired && maxRank.isEmpty())
                || (active != null && cooldown.isEmpty());
        if (bad) {
            ctx.logger().severe("Config 'runes." + id + "' needs base, " + (ratio ? "ratio (above 0)" : "per-rank")
                    + (maxRankRequired ? ", max-rank" : "") + (active != null ? ", cooldown" : "")
                    + " numbers. Rune '" + id + "' is not registered.");
            return Optional.empty();
        }

        RankValues values;
        if (maxRank.isPresent()) {
            int max = (int) Math.max(1, maxRank.getAsDouble());
            values = ratio
                    ? RankValues.multiplied(base.getAsDouble(), second.getAsDouble(), max)
                    : RankValues.of(base.getAsDouble(), second.getAsDouble(), max);
        } else {
            values = RankValues.of(base.getAsDouble(), second.getAsDouble());
        }

        EffectRegistry effects = ctx.get(EffectRegistry.class);
        RuneItem item = new RuneItem(id, rarity, Material.PAPER, id);
        Rune rune;
        if (active != null) {
            Effect<RuneClickEvent> click =
                    effects.register(active.apply(Effect.builder(effectId, EffectTriggers.CLICK)));
            rune = Rune.active(item, click.with(values), fits, job, RankValues.of(cooldown.getAsDouble(), 0));
        } else {
            rune = new Rune(item, effects.register(Effect.named(effectId)).with(values), fits, job);
        }
        // Extra numbers the description uses (a radius, a duration), read from the same config section.
        for (String key : describeKeys) {
            OptionalDouble number = config.runeNumber(id, key);
            if (number.isEmpty()) {
                ctx.logger().severe("Config 'runes." + id + "." + key + "' is missing: the description of '" + id
                        + "' cannot show it.");
                continue;
            }
            rune.withDescriptionValue(key, RankValues.of(number.getAsDouble(), 0));
        }
        if (capacityCost != null) {
            rune.withCapacityCost(capacityCost);
        }
        rune.withLook(look);
        ctx.get(RuneRegistry.class).register(rune);
        return Optional.of(rune);
    }
}
