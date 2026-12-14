package com.alfgoto.rune.foundations.triggers;

/** How a player broke a block (see Job Action in CONTEXT.md). */
public enum BreakCause {
    /** Broken with a tool in hand. */
    TOOL,
    /** Broken by a Rune effect acting for the player (see {@link Triggers#as(BreakCause, Runnable)}). */
    EFFECT,
    /** Broken with an empty hand. */
    HAND,
    /** Broken by the player's Allay (D37). It follows the tool but finds less (Finds x0.25). */
    ALLAY,
    /**
     * Broken by an area effect (Veinminer...) that the Allay's own break started (D37). Like {@link #EFFECT} (it
     * starts nothing), but still the Allay's: drops to the player's inventory, no durability, Finds x0.25.
     */
    ALLAY_EFFECT;

    /** True for a break the Allay made, or an effect its break started. */
    public boolean byAllay() {
        return this == ALLAY || this == ALLAY_EFFECT;
    }

    /** True for a break an effect made for the player (it never starts another effect). */
    public boolean byEffect() {
        return this == EFFECT || this == ALLAY_EFFECT;
    }
}
