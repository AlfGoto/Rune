package com.alfgoto.rune.gameplay.runes;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/** Fired <b>after</b> any install, uninstall or Rank change, on the player or on a piece of gear. */
public final class LoadoutChangeEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final LoadoutChange change;

    public LoadoutChangeEvent(LoadoutChange change) {
        this.change = change;
    }

    public LoadoutChange change() {
        return change;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }
}
