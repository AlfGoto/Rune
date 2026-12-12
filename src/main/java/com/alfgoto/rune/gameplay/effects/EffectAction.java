package com.alfgoto.rune.gameplay.effects;

/** What an Effect does once its Trigger fired and its Conditions passed. */
@FunctionalInterface
public interface EffectAction<E> {

    /** An action that does nothing: only for a test Rune whose Effect exists to be named. Passive Runes use {@link Effect#named}. */
    static <E> EffectAction<E> nothing() {
        return context -> {};
    }

    void run(EffectContext<E> context);
}
