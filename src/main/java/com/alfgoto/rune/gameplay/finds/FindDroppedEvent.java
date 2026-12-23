package com.alfgoto.rune.gameplay.finds;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** A Find dropped. Feedback plays the sound and the particle; Gameplay shows nothing. */
public final class FindDroppedEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final FindDef find;
    private final Location at;
    private final int amount;
    private final @Nullable Player player;

    public FindDroppedEvent(FindDef find, Location at, int amount, @Nullable Player player) {
        this.find = find;
        this.at = at;
        this.amount = amount;
        this.player = player;
    }

    public FindDef find() {
        return find;
    }

    /** The centre of the block it dropped from, or the bobber for a catch. */
    public Location at() {
        return at;
    }

    public int amount() {
        return amount;
    }

    /** The player who caused it; null for leaves that decayed. */
    public @Nullable Player player() {
        return player;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
