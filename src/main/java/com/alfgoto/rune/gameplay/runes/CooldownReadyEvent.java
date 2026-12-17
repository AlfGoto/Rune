package com.alfgoto.rune.gameplay.runes;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Fired once when a cooldown ends (an Active Rune or a click Trait is ready again). Visuals plays the "ready again"
 * cue. Fired by {@link CooldownService#sweep(Player)}, never when the player leaves.
 */
public final class CooldownReadyEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final String key;
    private final double cooldownSeconds;

    public CooldownReadyEvent(Player player, String key, double cooldownSeconds) {
        this.player = player;
        this.key = key;
        this.cooldownSeconds = cooldownSeconds;
    }

    public Player player() {
        return player;
    }

    /** The cooldown key (see {@link CooldownService}). */
    public String key() {
        return key;
    }

    /** How long the cooldown that just ended lasted (reduced), in seconds. */
    public double cooldownSeconds() {
        return cooldownSeconds;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
