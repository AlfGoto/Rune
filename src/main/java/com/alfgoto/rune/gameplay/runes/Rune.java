package com.alfgoto.rune.gameplay.runes;

import com.alfgoto.rune.foundations.registry.Identified;
import com.alfgoto.rune.foundations.registry.TestContent;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.gameplay.effects.EffectBinding;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.RankValues;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.text.Rarity;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeMap;
import org.jspecify.annotations.Nullable;

/**
 * A Rune: an Effect (with its value per Rank and optional Max Rank) on a Rune item, with the places it
 * fits. Its Rarity is the one of the item. The Rank is not here: it lives on each item stack.
 */
public final class Rune implements Identified {

    private final RuneItem item;
    private final EffectBinding<?> effect;
    private final Set<Fit> fits;
    private final @Nullable Job job;
    private final @Nullable RankValues cooldown;
    private final Map<String, java.util.function.IntToDoubleFunction> namedValues = new TreeMap<>();
    private String descriptionId;
    private int toggleFromRank = Integer.MAX_VALUE;
    private @Nullable String targetKey;
    private @Nullable Long capacityCostOverride;
    private RuneLook look = RuneLook.STANDARD;
    private boolean hidesTool;
    private boolean ownButton;
    private boolean echoes = true;
    private java.util.function.Predicate<java.util.UUID> running = player -> false;

    /** A general Rune (no Job). */
    public Rune(RuneItem item, EffectBinding<?> effect, Set<Fit> fits) {
        this(item, effect, fits, null);
    }

    /** A Rune of {@code job}: a Rune Cache dropped by that Job leans towards it. {@code null} means a general Rune. */
    public Rune(RuneItem item, EffectBinding<?> effect, Set<Fit> fits, @Nullable Job job) {
        this(item, effect, fits, job, null);
    }

    /**
     * An Active Rune: its Effect runs on a right-click from any slot, then the Rune is on cooldown for
     * {@code cooldownSeconds} (base + growth per Rank, in seconds).
     */
    public static Rune active(
            RuneItem item,
            EffectBinding<RuneClickEvent> effect,
            Set<Fit> fits,
            @Nullable Job job,
            RankValues cooldownSeconds) {
        return new Rune(item, effect, fits, job, Objects.requireNonNull(cooldownSeconds, "cooldownSeconds"));
    }

    private Rune(
            RuneItem item,
            EffectBinding<?> effect,
            Set<Fit> fits,
            @Nullable Job job,
            @Nullable RankValues cooldown) {
        this.job = job;
        this.cooldown = cooldown;
        this.item = Objects.requireNonNull(item, "item");
        this.descriptionId = item.id();
        this.effect = Objects.requireNonNull(effect, "effect");
        Objects.requireNonNull(fits, "fits");
        if (fits.isEmpty()) {
            throw new IllegalArgumentException("A Rune must fit somewhere: " + item.id());
        }
        this.fits = Set.copyOf(fits);
        if ((cooldown != null) != (effect.effect().trigger() == EffectTriggers.CLICK)) {
            throw new IllegalArgumentException(
                    "A Rune with a click Trigger must be built with Rune.active, and only those: " + item.id());
        }
    }

    @Override
    public String id() {
        return item.id();
    }

    public RuneItem item() {
        return item;
    }

    /**
     * True for a test Rune (id starting with {@code test_}): only given by debug commands, never by loot
     * (Rune Caches, Quest rewards) nor shown in the Cache opening.
     */
    public boolean isTest() {
        return TestContent.isTest(id());
    }

    /** True for an Active Rune: it runs on a right-click, from any slot, and has a cooldown. */
    public boolean isActive() {
        return cooldown != null;
    }

    /** The cooldown in seconds at {@code rank}. Throws if this is not an Active Rune. */
    public double cooldownSeconds(int rank) {
        if (cooldown == null) {
            throw new IllegalStateException("Not an Active Rune: " + id());
        }
        return cooldown.at(rank);
    }

    /**
     * Declares an extra named value for the description of this Rune (a radius, a duration...), per Rank. The
     * description template reads it as {@code {name}}. {@code value} and {@code cooldown} are always provided
     * and cannot be used as names. Call it before the Rune is used (menus, lore).
     */
    public Rune withDescriptionValue(String name, RankValues values) {
        Objects.requireNonNull(values, "values");
        return withDescriptionValue(name, (java.util.function.IntToDoubleFunction) values::at);
    }

    /** Same as {@link #withDescriptionValue(String, RankValues)} for a value that is not linear in the Rank. */
    public Rune withDescriptionValue(String name, java.util.function.IntToDoubleFunction valueAtRank) {
        if (!name.matches("[a-z][a-z0-9_]*") || name.equals("value") || name.equals("cooldown")) {
            throw new IllegalArgumentException("Bad description value name: " + name);
        }
        namedValues.put(name, Objects.requireNonNull(valueAtRank, "valueAtRank"));
        return this;
    }

    /**
     * Makes this Rune a variant: its description is the shared template {@code rune.item.<templateId>.desc}
     * shared by several Runes, and the placeholder {@code target} is the text of the lang key
     * {@code targetLangKey} (a Place). Call it before the Rune is used (menus, lore).
     */
    public Rune withDescriptionTemplate(String templateId, String targetLangKey) {
        if (!templateId.matches("[a-z][a-z0-9_]*")) {
            throw new IllegalArgumentException("Bad description template id: " + templateId);
        }
        this.descriptionId = templateId;
        this.targetKey = Objects.requireNonNull(targetLangKey, "targetLangKey");
        return this;
    }

    /**
     * From {@code rank} on, the description is {@code rune.item.<id>_toggle.desc} instead (a toggle Rank has no
     * duration to show). Call it before the Rune is used (menus, lore).
     */
    public Rune withToggleDescription(int rank) {
        this.toggleFromRank = rank;
        return this;
    }

    /** While this Rune is active, the tool that carries it is invisible (see {@link ToolHider}). */
    public Rune hidesTool() {
        this.hidesTool = true;
        return this;
    }

    /** True when the tool is hidden while this Rune is active. */
    public boolean hidesToolWhenActive() {
        return hidesTool;
    }

    /** Marks an Active Rune with its own button instead of the right-click (see {@link RuneSpec#ownButton}). */
    public Rune ownButton() {
        this.ownButton = true;
        return this;
    }

    /** True for an Active Rune with its own button. {@link #isActive} is only the right-click ones. */
    public boolean hasOwnButton() {
        return ownButton;
    }

    /** The Echo Rune never fires this one a second time (see {@link RuneSpec#noEcho}). */
    public Rune noEcho() {
        this.echoes = false;
        return this;
    }

    /** False for a Rune the Echo Rune must not fire a second time. */
    public boolean echoes() {
        return echoes;
    }

    /** See {@link RuneSpec#runningWhile}. */
    public Rune runningWhile(java.util.function.Predicate<java.util.UUID> running) {
        this.running = Objects.requireNonNull(running, "running");
        return this;
    }

    /** True while the last use of this Rune still runs for {@code player}. */
    public boolean isRunning(java.util.UUID player) {
        return running.test(player);
    }

    /** The lang key of this Rune's description template: its own id, or the shared template of a variant. */
    public String descriptionKey() {
        return "rune.item." + descriptionId + ".desc";
    }

    /** The lang key of the description at {@code rank}: the toggle one from the toggle Rank on, else the normal one. */
    public String descriptionKey(int rank) {
        return rank >= toggleFromRank ? "rune.item." + descriptionId + "_toggle.desc" : descriptionKey();
    }

    /** The lang key of the toggle description, or empty if this Rune has none. */
    public Optional<String> toggleDescriptionKey() {
        return toggleFromRank == Integer.MAX_VALUE ? Optional.empty() : Optional.of(descriptionKey(toggleFromRank));
    }

    /** The lang key of the {@code target} text of a variant Rune, or empty. */
    public Optional<String> descriptionTarget() {
        return Optional.ofNullable(targetKey);
    }

    /** The placeholder names a description of this Rune may use: its values, plus {@code target} for a variant. */
    public Set<String> descriptionNames() {
        Set<String> names = new java.util.LinkedHashSet<>(descriptionValues(1).keySet());
        if (targetKey != null) {
            names.add("target");
        }
        return names;
    }

    /**
     * The named values a description template can use at {@code rank}: {@code value} (the Effect value),
     * {@code cooldown} (Active Runes, in seconds) and the extras of {@link #withDescriptionValue}.
     */
    public Map<String, Double> descriptionValues(int rank) {
        Map<String, Double> out = new LinkedHashMap<>();
        out.put("value", effect.valueAt(rank));
        if (cooldown != null) {
            out.put("cooldown", cooldown.at(rank));
        }
        namedValues.forEach((name, values) -> out.put(name, values.applyAsDouble(rank)));
        return out;
    }

    /**
     * Sets a fixed Capacity Cost for every Rank instead of the Rarity rule (D27). Only for pure utility Runes that
     * are not strong. Call it before the Rune is used (menus, lore).
     */
    public Rune withCapacityCost(long cost) {
        if (rarity().isCursed()) {
            throw new IllegalStateException("A Cursed Rune always has the Cursed Capacity Cost: " + id());
        }
        if (cost < 1) {
            throw new IllegalArgumentException("Capacity Cost override must be at least 1: " + id());
        }
        this.capacityCostOverride = cost;
        return this;
    }

    /** The Capacity Cost override, or empty if this Rune uses the Rarity rule. Read the cost with {@link RuneRegistry#capacityCost}. */
    public java.util.OptionalLong capacityCostOverride() {
        return capacityCostOverride == null
                ? java.util.OptionalLong.empty()
                : java.util.OptionalLong.of(capacityCostOverride);
    }

    /** Sets how this Rune looks (D36 hook). Call it before the Rune is used (menus, lore). */
    public Rune withLook(RuneLook look) {
        this.look = Objects.requireNonNull(look, "look");
        return this;
    }

    public RuneLook look() {
        return look;
    }

    /** The Job this Rune belongs to, or empty for a general Rune. */
    public Optional<Job> job() {
        return Optional.ofNullable(job);
    }

    public Rarity rarity() {
        return item.rarity();
    }

    public EffectBinding<?> effect() {
        return effect;
    }

    /** The places this Rune fits, in {@link Fit} order. */
    public Set<Fit> fits() {
        return EnumSet.copyOf(fits);
    }

    /** The Max Rank, or empty if this Rune has none. */
    public OptionalInt maxRank() {
        return effect.values().maxRank();
    }

    /** True if {@code rank} is a valid Rank for this Rune. Check it when ranking up or giving. */
    public boolean allowsRank(int rank) {
        return effect.values().allows(rank);
    }
}
