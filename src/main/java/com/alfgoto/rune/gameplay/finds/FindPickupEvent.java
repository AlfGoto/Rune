package com.alfgoto.rune.gameplay.finds;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/** A player picked a Find up. The Trove armor listens to it. */
public final class FindPickupEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final String findId;
    private final ItemStack item;

    public FindPickupEvent(Player player, String findId, ItemStack item) {
        this.player = player;
        this.findId = findId;
        this.item = item;
    }

    public Player player() {
        return player;
    }

    /** The id of the Find (e.g. {@code ancient_bone}). */
    public String findId() {
        return findId;
    }

    /** The stack picked up (a copy). */
    public ItemStack item() {
        return item;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
