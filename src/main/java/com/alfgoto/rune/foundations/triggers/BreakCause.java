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
    ALLAY
}
