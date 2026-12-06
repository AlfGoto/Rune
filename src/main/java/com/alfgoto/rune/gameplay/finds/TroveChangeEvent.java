package com.alfgoto.rune.gameplay.finds;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * A player's Trove charges changed: one more after a Find, or all lost after the reset time.
 * The flag tells if the player wears a piece with a Trove Trait (only then is it shown).
 */
public final class TroveChangeEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final int charges;
    private final int maxCharges;
    private final boolean wearingTroveGear;

    public TroveChangeEvent(Player player, int charges, int maxCharges, boolean wearingTroveGear) {
        this.player = player;
        this.charges = charges;
        this.maxCharges = maxCharges;
        this.wearingTroveGear = wearingTroveGear;
    }

    public Player player() {
        return player;
    }

    /** The charges after the change (0 = all lost). */
    public int charges() {
        return charges;
    }

    public int maxCharges() {
        return maxCharges;
    }

    public boolean wearingTroveGear() {
        return wearingTroveGear;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
