package com.alfgoto.rune.gameplay.items;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/**
 * What makes a {@link RuneItem} a Rune Tool: the overrides of its stats. A {@code null} override
 * means "default from Rarity / Harvest Tier" (see {@link ToolStats}).
 *
 * @param tierOffset Harvest Tier shift from the Rarity default: -1, 0 or +1
 * @param speed mining speed override
 * @param durability durability override
 * @param slots Rune slots override
 * @param capacity Capacity override
 * @param trait id of the tool's Trait (shown in the lore), or {@code null} for none
 * @param traitBindings the Trait bindings: what the Trait does (empty for none)
 * @param capacityModifier added to the Capacity (negative = drawback)
 * @param traitValues the named values the Trait description can use (see {@link #described}), by name
 * @param particles what a Relic shows around the player while held in the main hand (empty for none)
 * @param kind the kind of tool when the base material is not enough to tell (a dagger), or {@code null}
 */
public record ToolSpec(
        int tierOffset,
        @Nullable Float speed,
        @Nullable Integer durability,
        @Nullable Integer slots,
        @Nullable Integer capacity,
        @Nullable String trait,
        List<TraitBinding> traitBindings,
        int capacityModifier,
        Map<String, Double> traitValues,
        List<RelicParticle> particles,
        @Nullable ToolKind kind) {

    /** A plain tool: every stat from its Rarity. */
    public static final ToolSpec DEFAULT = new ToolSpec(0, null, null, null, null, null);

    /** A tool with a Trait id only (no bindings, no Capacity change). */
    public ToolSpec(
            int tierOffset,
            @Nullable Float speed,
            @Nullable Integer durability,
            @Nullable Integer slots,
            @Nullable Integer capacity,
            @Nullable String trait) {
        this(tierOffset, speed, durability, slots, capacity, trait, List.of(), 0, Map.of(), List.of(), null);
    }

    public ToolSpec {
        particles = List.copyOf(particles);
        traitBindings = List.copyOf(traitBindings);
        traitValues = Map.copyOf(traitValues);
        if (tierOffset < -1 || tierOffset > 1) {
            throw new IllegalArgumentException("Harvest Tier offset must be -1, 0 or 1: " + tierOffset);
        }
        if (speed != null && !(speed > 0)) {
            throw new IllegalArgumentException("Speed must be greater than 0: " + speed);
        }
        if (durability != null && durability < 1) {
            throw new IllegalArgumentException("Durability must be at least 1: " + durability);
        }
        if (slots != null && slots < 0) {
            throw new IllegalArgumentException("Slots cannot be negative: " + slots);
        }
        if (capacity != null && capacity < 0) {
            throw new IllegalArgumentException("Capacity cannot be negative: " + capacity);
        }
    }

    /** The same tool as a {@code newKind} (a dagger shares the sword's base material). */
    public ToolSpec withKind(ToolKind newKind) {
        return new ToolSpec(
                tierOffset,
                speed,
                durability,
                slots,
                capacity,
                trait,
                traitBindings,
                capacityModifier,
                traitValues,
                particles,
                newKind);
    }

    public Optional<String> traitId() {
        return Optional.ofNullable(trait);
    }

    public ToolSpec withTierOffset(int offset) {
        return new ToolSpec(
                offset,
                speed,
                durability,
                slots,
                capacity,
                trait,
                traitBindings,
                capacityModifier,
                traitValues,
                particles,
                kind);
    }

    /** The same tool with a Trait: its id, its Capacity modifier and its bindings. */
    public ToolSpec withTrait(String id, int capacityModifier, TraitBinding... bindings) {
        return new ToolSpec(
                tierOffset,
                speed,
                durability,
                slots,
                capacity,
                id,
                List.of(bindings),
                capacityModifier,
                traitValues,
                particles,
                kind);
    }

    /** The same tool with another durability. */
    public ToolSpec withDurability(int newDurability) {
        return new ToolSpec(
                tierOffset,
                speed,
                newDurability,
                slots,
                capacity,
                trait,
                traitBindings,
                capacityModifier,
                traitValues,
                particles,
                kind);
    }

    /**
     * The same tool with one more named value for its Trait description ({@code rune.trait.<id>}), e.g.
     * {@code described("fortune", 15)} fills {@code {fortune}}. The numbers come from the config, like the Trait
     * bindings: they are never written in a lang file.
     */
    public ToolSpec described(String name, double value) {
        Map<String, Double> values = new LinkedHashMap<>(traitValues);
        values.put(name, value);
        return new ToolSpec(
                tierOffset, speed, durability, slots, capacity, trait, traitBindings, capacityModifier, values, particles, kind);
    }

    /** The same tool with Relic particles: what it shows around the player while held in the main hand. */
    public ToolSpec withParticles(RelicParticle... shown) {
        return new ToolSpec(
                tierOffset,
                speed,
                durability,
                slots,
                capacity,
                trait,
                traitBindings,
                capacityModifier,
                traitValues,
                List.of(shown),
                kind);
    }
}
