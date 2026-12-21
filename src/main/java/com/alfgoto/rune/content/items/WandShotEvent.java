package com.alfgoto.rune.content.items;

import java.util.List;
import org.bukkit.Location;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/** Fired after a wand shot: what its laser hit. For wand Traits that act where the beam lands. */
final class WandShotEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final Location end;
    private final List<Mob> hits;

    WandShotEvent(Player player, Location end, List<Mob> hits) {
        this.player = player;
        this.end = end.clone();
        this.hits = List.copyOf(hits);
    }

    Player player() {
        return player;
    }

    /** Where the beam stops: the first solid block, or the end of the range. */
    Location end() {
        return end.clone();
    }

    /** The mobs on the beam, in no special order. */
    List<Mob> hits() {
        return hits;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }
}
