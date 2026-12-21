package com.alfgoto.rune.gameplay.weapons;

import java.util.List;
import org.bukkit.Location;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Fired after a weapon copy shot: one arrow, or one beam. A shot of a copy fires no bow event, so weapon Traits that
 * act on a shot (fast arrows, fire burst, fireball) listen here and read {@link #copy()}, never the held item.
 */
public final class CopyShotEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player owner;
    private final WeaponCopy copy;
    private final Location muzzle;
    private final AbstractArrow arrow;
    private final Location end;
    private final List<Mob> hits;

    public CopyShotEvent(
            Player owner, WeaponCopy copy, Location muzzle, AbstractArrow arrow, Location end, List<Mob> hits) {
        this.owner = owner;
        this.copy = copy;
        this.muzzle = muzzle.clone();
        this.arrow = arrow;
        this.end = end == null ? null : end.clone();
        this.hits = List.copyOf(hits);
    }

    public Player owner() {
        return owner;
    }

    public WeaponCopy copy() {
        return copy;
    }

    /** Where the shot starts (for a beam, its direction is the aim). */
    public Location muzzle() {
        return muzzle.clone();
    }

    /** The arrow shot, or null for a beam. */
    public AbstractArrow arrow() {
        return arrow;
    }

    /** Where the beam stops, or null for an arrow. */
    public Location end() {
        return end == null ? null : end.clone();
    }

    /** The mobs the beam hit (empty for an arrow). */
    public List<Mob> hits() {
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
