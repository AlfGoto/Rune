package com.alfgoto.rune.gameplay.runes;

import java.util.List;
import org.bukkit.entity.Player;

/**
 * Hears what a right-click did to the Active Runes, to show it to the player. Registered with
 * {@link ActiveRunes#addListener}.
 */
public interface ActiveRuneListener {

    /** A Rune that ran and is now on cooldown for {@code seconds}. */
    record Used(Rune rune, double seconds) {}

    /** A Rune that was skipped: still on cooldown for {@code secondsLeft}. */
    record Recharging(Rune rune, double secondsLeft) {}

    /** One call per click, with every Rune that ran and every Rune that was skipped, so one message shows both. */
    void onClick(Player player, List<Used> used, List<Recharging> recharging);
}
