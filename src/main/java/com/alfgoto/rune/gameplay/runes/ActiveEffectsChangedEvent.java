package com.alfgoto.rune.gameplay.runes;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/** Fired after the {@link ActiveEffects} of {@code player} changed (join, held slot, armor, Loadout, durability). */
public final class ActiveEffectsChangedEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;

    public ActiveEffectsChangedEvent(Player player) {
        this.player = player;
    }

    public Player player() {
        return player;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }
}
