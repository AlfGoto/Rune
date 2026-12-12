package com.alfgoto.rune.gameplay.effects;

import com.alfgoto.rune.foundations.registry.Identified;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * "When X happens, if Y, do Z": a Trigger, Conditions and an action. Runes and Traits are built on it.
 *
 * <p>The Effect holds no numbers. {@link #with} binds it to a base value and a growth per Rank.
 */
public final class Effect<E> implements Identified {

    private final String id;
    private final Trigger<E> trigger;
    private final List<Condition<E>> conditions;
    private final EffectAction<E> action;

    private Effect(String id, Trigger<E> trigger, List<Condition<E>> conditions, EffectAction<E> action) {
        this.id = id;
        this.trigger = trigger;
        this.conditions = List.copyOf(conditions);
        this.action = action;
    }

    public static <E> Builder<E> builder(String id, Trigger<E> trigger) {
        return new Builder<>(id, trigger);
    }

    /**
     * A passive Effect: a named value with nothing to run (D45). The system that needs the value (drops, speed,
     * protection...) reads it by this id. Passive Runes and Traits use this, never an empty action.
     */
    public static Effect<RuneBlockBreakEvent> named(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Effect id must not be blank");
        }
        return new Effect<>(id, EffectTriggers.BLOCK_BREAK, List.of(), EffectAction.nothing());
    }

    @Override
    public String id() {
        return id;
    }

    public Trigger<E> trigger() {
        return trigger;
    }

    /** Binds this Effect to a base value and a growth per Rank, no Max Rank (e.g. {@code effect.with(5, 5)}). */
    public EffectBinding<E> with(double base, double perRank) {
        return new EffectBinding<>(this, RankValues.of(base, perRank));
    }

    /** Same as {@link #with(double, double)} with a Max Rank. */
    public EffectBinding<E> with(double base, double perRank, int maxRank) {
        return new EffectBinding<>(this, RankValues.of(base, perRank, maxRank));
    }

    public EffectBinding<E> with(RankValues values) {
        return new EffectBinding<>(this, values);
    }

    /** Runs the Effect once. Returns true if every Condition passed and the action ran. */
    boolean run(E event, int rank, double value) {
        EffectContext<E> context = new EffectContext<>(event, trigger.playerOf(event), rank, value);
        for (Condition<E> condition : conditions) {
            if (!condition.test(context)) {
                return false;
            }
        }
        action.run(context);
        return true;
    }

    public static final class Builder<E> {

        private final String id;
        private final Trigger<E> trigger;
        private final List<Condition<E>> conditions = new ArrayList<>();

        private Builder(String id, Trigger<E> trigger) {
            if (id == null || id.isBlank()) {
                throw new IllegalArgumentException("Effect id must not be blank");
            }
            this.id = id;
            this.trigger = Objects.requireNonNull(trigger, "trigger");
        }

        /** Adds a Condition. All Conditions must pass. */
        public Builder<E> when(Condition<E> condition) {
            conditions.add(Objects.requireNonNull(condition, "condition"));
            return this;
        }

        /** Sets the action and builds the Effect. */
        public Effect<E> does(EffectAction<E> action) {
            return new Effect<>(id, trigger, conditions, Objects.requireNonNull(action, "action"));
        }
    }
}
