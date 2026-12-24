package com.alfgoto.rune.gameplay.runes;

import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import org.bukkit.entity.Player;

/** Hears what happens to Active Runes, to show it to the player. Registered with {@link ActiveRunes#addListener}. */
public interface ActiveRuneListener {

    /** The Rune ran for {@code click}, at {@code rank}. Called before {@link #onUsed}. */
    default void onFired(RuneClickEvent click, Rune rune, int rank) {}

    /** The Rune ran and is now on cooldown for {@code seconds}. */
    default void onUsed(Player player, Rune rune, double seconds) {}

    /** The click was refused: the Rune is still on cooldown for {@code secondsLeft}. */
    default void onCooldown(Player player, Rune rune, double secondsLeft) {}

    /** One click is done: every Rune of the tool was handled. Show one message for the whole click here. */
    default void onClickDone(Player player) {}
}
