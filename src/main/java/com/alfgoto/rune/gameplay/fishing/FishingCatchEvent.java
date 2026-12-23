package com.alfgoto.rune.gameplay.fishing;

import com.alfgoto.rune.gameplay.rewards.Drop;
import org.bukkit.Location;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.jspecify.annotations.Nullable;

/**
 * A player caught something in a Fishing Spot. The {@link Drop} says what, and its Rarity is never {@code null}. One
 * reel-in fires it once per catch: a rod may bring up several ({@link FishingLoot#extraCatches}).
 */
public final class FishingCatchEvent extends PlayerEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Drop drop;
    private final Location bobber;
    private final @Nullable Extra extra;

    /** An extra catch: the vanilla catch it comes with, and the item that flies out for it. */
    record Extra(PlayerFishEvent reel, Item item) {}

    FishingCatchEvent(Player player, Drop drop, Location bobber) {
        this(player, drop, bobber, null);
    }

    FishingCatchEvent(Player player, Drop drop, Location bobber, @Nullable Extra extra) {
        super(player);
        this.drop = drop;
        this.bobber = bobber;
        this.extra = extra;
    }

    /** Null for the first catch of a reel-in: vanilla's own {@link PlayerFishEvent} and item cover that one. */
    @Nullable Extra extra() {
        return extra;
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
