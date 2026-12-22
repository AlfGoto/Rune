package com.alfgoto.rune.foundations.input;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * A player pressed Space (once per press, not while it is held). Fired by {@link KeyReader}: {@link #where} says
 * what the player was doing, {@link #sneakSeconds} how long sneak had been held.
 */
public final class JumpPressEvent extends Event {

    /** What the player was doing when they pressed Space. */
    public enum Where {
        GROUND,
        AIR,
        WATER,
        BOAT,
        /** Riding anything that is not a boat. */
        MOUNT,
        /** The wings were already open: the press that opens them counts as {@link #AIR}. */
        GLIDING
    }

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final Where where;
    private final double sneakSeconds;

    public JumpPressEvent(Player player, Where where, double sneakSeconds) {
        this.player = player;
        this.where = where;
        this.sneakSeconds = sneakSeconds;
    }

    public Player player() {
        return player;
    }

    public Where where() {
        return where;
    }

    /** Seconds sneak had been held at this press; 0 when it was not held. */
    public double sneakSeconds() {
        return sneakSeconds;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }
}
