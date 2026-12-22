package com.alfgoto.rune.foundations.input;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * A player pressed the same movement key twice, quickly. Fired by {@link KeyReader}, on foot or not: the listener
 * checks what the player is doing (riding, gliding...).
 */
public final class DoubleTapEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final Direction direction;
    private final boolean sneaking;

    public DoubleTapEvent(Player player, Direction direction, boolean sneaking) {
        this.player = player;
        this.direction = direction;
        this.sneaking = sneaking;
    }

    public Player player() {
        return player;
    }

    public Direction direction() {
        return direction;
    }

    /** Whether sneak was held at the second press. */
    public boolean sneaking() {
        return sneaking;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }
}
