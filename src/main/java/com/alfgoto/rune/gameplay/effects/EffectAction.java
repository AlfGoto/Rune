package com.alfgoto.rune.gameplay.effects;

/** What an Effect does once its Trigger fired and its Conditions passed. */
@FunctionalInterface
public interface EffectAction<E> {

    /** An action that does nothing: used by {@link Effect#named} for a passive Effect that only exists to be named, and by test Runes. */
    static <E> EffectAction<E> nothing() {
        return context -> {};
    }

    void run(EffectContext<E> context);
}
