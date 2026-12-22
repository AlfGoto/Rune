package com.alfgoto.rune.gameplay.fishing;

import com.alfgoto.rune.gameplay.rewards.Drop;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

/** A player caught something in a Fishing Spot. The {@link Drop} says what, and its Rarity is never {@code null}. */
public final class FishingCatchEvent extends PlayerEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Drop drop;
    private final Location bobber;

    FishingCatchEvent(Player player, Drop drop, Location bobber) {
        super(player);
        this.drop = drop;
        this.bobber = bobber;
    }

    public Drop drop() {
        return drop;
    }

    /** Where the bobber was. */
    public Location bobber() {
        return bobber.clone();
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
