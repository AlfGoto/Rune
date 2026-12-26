package com.alfgoto.rune.gameplay.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectRegistry;
import com.alfgoto.rune.gameplay.effects.RankValues;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.UUID;
import java.util.function.IntToDoubleFunction;
import java.util.function.Predicate;
import java.util.function.Supplier;
import org.bukkit.Material;
import org.jspecify.annotations.Nullable;

/**
 * The one way to build a Rune from config. It reads {@code runes.<id>} (base, per-rank, max-rank
 * optional), registers the Effect and the Rune, and checks the config once. A missing number logs one error and
 * the Rune is not registered.
 *
 * <p>Passive Runes are named values (D45): the system that needs the value reads it by the effect id. An Active
 * Rune ({@link #active}) keeps its Trigger and Conditions: the module builds the Effect, the spec reads the numbers.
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
    private String model;
    private @Nullable Job job;
    private @Nullable RankValues fixedValues;
    private int rankValueCap;
    private final List<String> requiredKeys = new ArrayList<>();
    private final Map<String, IntToDoubleFunction> describeFunctions = new LinkedHashMap<>();
    private @Nullable Supplier<Effect<RuneClickEvent>> activeEffect;
    private @Nullable RankValues fixedCooldown;
    private boolean hidesTool;
    private boolean ownButton;
    private boolean cooldownAtEnd;
    private @Nullable Predicate<UUID> running;

    private RuneSpec(RuneContext ctx, String id) {
        this.ctx = Objects.requireNonNull(ctx, "ctx");
        this.id = Objects.requireNonNull(id, "id");
        this.effectId = id;
        this.model = id;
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

    /** The Job of the Rune: a Rune Cache dropped by that Job leans towards it. */
    public RuneSpec job(Job job) {
        this.job = Objects.requireNonNull(job, "job");
        return this;
    }

    /** The item model when it is not the Rune id (a test Rune sharing a model). */
    public RuneSpec model(String model) {
        this.model = Objects.requireNonNull(model, "model");
        return this;
    }

    /** Values that are not in {@code runes.<id>} (a test Rune, or numbers under another config path). */
    public RuneSpec values(RankValues values) {
        this.fixedValues = Objects.requireNonNull(values, "values");
        return this;
    }

    /**
     * The value is the Rank itself (1, 2, 3...). The Max Rank is config {@code max-rank}, at most {@code cap}
     * (and {@code cap} when it is optional and missing).
     */
    public RuneSpec valueIsRank(int cap) {
        this.rankValueCap = cap;
        return this;
    }

    /** Config numbers the Effect or listener reads itself: checked with the others, not shown in the description. */
    public RuneSpec require(String... configKeys) {
        requiredKeys.addAll(List.of(configKeys));
        return this;
    }

    /** An extra description value that is not linear in the Rank (a width, a size). */
    public RuneSpec describe(String name, IntToDoubleFunction valueAtRank) {
        describeFunctions.put(name, Objects.requireNonNull(valueAtRank, "valueAtRank"));
        return this;
    }

    /**
     * Makes it an Active Rune. {@code effect} builds the click Effect (it is called once, after the config is
     * checked, so it can read the numbers). The cooldown is config {@code cooldown} plus optional
     * {@code cooldown-per-rank}, unless {@link #cooldown} is set.
     */
    public RuneSpec active(Supplier<Effect<RuneClickEvent>> effect) {
        this.activeEffect = Objects.requireNonNull(effect, "effect");
        return this;
    }

    /**
     * The cooldown starts when the effect ends ({@code activations.ended(...)}), so {@link #cooldown} is 0. Blood Price
     * still counts it as an effect with a cooldown.
     */
    public RuneSpec cooldownAtEnd() {
        this.cooldownAtEnd = true;
        return this;
    }

    /** A cooldown that is not in config (a test Rune, or none at all). */
    public RuneSpec cooldown(RankValues cooldown) {
        this.fixedCooldown = Objects.requireNonNull(cooldown, "cooldown");
        return this;
    }

    /**
     * An Active Rune with its own button instead of the right-click (Agility Runes, e.g. Dash): the module listens
     * to the key itself. Its description says the button.
     */
    public RuneSpec ownButton() {
        this.ownButton = true;
        return this;
    }

    /**
     * For an Active Rune that lasts a while: true while its last use still runs for the player. The Echo Rune waits
     * for the end before it fires again. A click while it runs turns it off (Turret, Worm Form, Flying Sword): that
     * click gets no echo.
     */
    public RuneSpec runningWhile(Predicate<UUID> running) {
        this.running = Objects.requireNonNull(running, "running");
        return this;
    }

    /**
     * While this Rune is active for the player, the tool in their hand is invisible (hand and hotbar). The Rune's
     * module tells {@link ToolHider#activeWhen} when it is active. No other hiding code is needed.
     */
    public RuneSpec hidesTool() {
        this.hidesTool = true;
        return this;
    }

    /** The look of the Rune (D36 hook). */
    public RuneSpec look(RuneLook look) {
        this.look = Objects.requireNonNull(look, "look");
        return this;
    }

    /** Checks the config, registers the Effect and the Rune. Empty (and an error logged) if the config is incomplete. */
    public Optional<Rune> register() {
        Rarity rarity = Objects.requireNonNull(this.rarity, "rarity of " + id);
        Set<Fit> fits = Objects.requireNonNull(this.fits, "fits of " + id);
        var config = ctx.config();
        boolean fromConfig = fixedValues == null;
        boolean configCooldown = activeEffect != null && fixedCooldown == null;
        OptionalDouble base = fromConfig && rankValueCap == 0 ? config.runeNumber(id, "base") : OptionalDouble.of(0);
        OptionalDouble second = fromConfig && rankValueCap == 0
                ? config.runeNumber(id, ratio ? "ratio" : "per-rank")
                : OptionalDouble.of(1);
        OptionalDouble maxRank = config.runeNumber(id, "max-rank");
        List<String> missing = new ArrayList<>();
        if (fromConfig && rankValueCap == 0) {
            if (base.isEmpty()) {
                missing.add("base");
            }
            if (second.isEmpty() || (ratio && second.getAsDouble() <= 0)) {
                missing.add(ratio ? "ratio (above 0)" : "per-rank");
            }
        }
        if (fromConfig && maxRankRequired && maxRank.isEmpty()) {
            missing.add("max-rank");
        }
        if (configCooldown && config.runeNumber(id, "cooldown").isEmpty()) {
            missing.add("cooldown");
        }
        for (String key : describeKeys) {
            if (config.runeNumber(id, key).isEmpty()) {
                missing.add(key);
            }
        }
        for (String key : requiredKeys) {
            if (config.runeNumber(id, key).isEmpty()) {
                missing.add(key);
            }
        }
        if (!missing.isEmpty()) {
            ctx.logger().severe("Config 'runes." + id + "' needs " + String.join(", ", missing)
                    + " numbers. Rune '" + id + "' is not registered.");
            return Optional.empty();
        }

        RankValues values;
        if (!fromConfig) {
            values = fixedValues;
        } else if (rankValueCap > 0) {
            int max = maxRank.isPresent() ? (int) Math.max(1, Math.min(rankValueCap, maxRank.getAsDouble())) : rankValueCap;
            values = RankValues.of(1, 1, max);
        } else if (maxRank.isPresent()) {
            int max = (int) Math.max(1, maxRank.getAsDouble());
            values = ratio
                    ? RankValues.multiplied(base.getAsDouble(), second.getAsDouble(), max)
                    : RankValues.of(base.getAsDouble(), second.getAsDouble(), max);
        } else {
            values = RankValues.of(base.getAsDouble(), second.getAsDouble());
        }

        EffectRegistry effects = ctx.get(EffectRegistry.class);
        RuneItem item = new RuneItem(id, rarity, Material.PAPER, model);
        Rune rune;
        if (activeEffect != null) {
            RankValues cooldown = fixedCooldown;
            if (cooldown == null) {
                double cooldownBase = config.runeNumber(id, "cooldown").getAsDouble();
                double cooldownGrowth = config.runeNumber(id, "cooldown-per-rank").orElse(0);
                cooldown = values.maxRank().isPresent()
                        ? RankValues.of(cooldownBase, cooldownGrowth, values.maxRank().getAsInt())
                        : RankValues.of(cooldownBase, cooldownGrowth);
            }
            rune = Rune.active(item, effects.register(activeEffect.get()).with(values), fits, job, cooldown);
        } else {
            rune = new Rune(item, effects.register(Effect.named(effectId)).with(values), fits, job);
        }
        // Extra numbers the description uses (a radius, a duration), read from the same config section.
        for (String key : describeKeys) {
            rune.withDescriptionValue(key, RankValues.of(config.runeNumber(id, key).getAsDouble(), 0));
        }
        describeFunctions.forEach(rune::withDescriptionValue);
        if (capacityCost != null) {
            rune.withCapacityCost(capacityCost);
        }
        rune.withLook(look);
        if (hidesTool) {
            rune.hidesTool();
        }
        if (cooldownAtEnd) {
            rune.cooldownAtEnd();
        }
        if (ownButton) {
            rune.ownButton();
        }
        if (running != null) {
            rune.runningWhile(running);
        }
        ctx.get(RuneRegistry.class).register(rune);
        return Optional.of(rune);
    }
}
