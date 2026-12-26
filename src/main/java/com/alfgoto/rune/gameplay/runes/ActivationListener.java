package com.alfgoto.rune.gameplay.runes;

import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/** Hears the result of one input, to show it to the player. Registered with {@link Activations#addListener}. */
public interface ActivationListener {

    /**
     * What one use did. {@code seconds} is the cooldown it started, or the time left when {@code recharging}
     * (then the effect did not fire).
     */
    record Outcome(Component name, double seconds, boolean recharging) {}

    /** One input is done: show one message for all {@code outcomes} (never empty). */
    void onInput(Player player, List<Outcome> outcomes);
}
