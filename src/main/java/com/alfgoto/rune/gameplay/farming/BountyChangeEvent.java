package com.alfgoto.rune.gameplay.farming;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * A player's Bounty charges changed: a new crop type, or a type that ran out. The flag tells if the player wears
 * a piece with a Bounty Trait (only then is it shown).
 */
public final class BountyChangeEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final int charges;
    private final int maxCharges;
    private final boolean wearingBountyGear;

    public BountyChangeEvent(Player player, int charges, int maxCharges, boolean wearingBountyGear) {
        this.player = player;
        this.charges = charges;
        this.maxCharges = maxCharges;
        this.wearingBountyGear = wearingBountyGear;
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

    public boolean wearingBountyGear() {
        return wearingBountyGear;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
