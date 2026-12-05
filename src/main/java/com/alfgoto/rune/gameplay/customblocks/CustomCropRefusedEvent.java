package com.alfgoto.rune.gameplay.customblocks;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/** A player tried something a Custom crop does not allow. Visuals tell them why (Gameplay never draws text). */
public final class CustomCropRefusedEvent extends Event {

    public enum Reason {
        /** Their Job Level is below the crop's {@link CropRules#minLevel()}. */
        LEVEL_TOO_LOW,
        /** Bone meal (and every instant growth) does nothing on it. */
        NO_BOOST
    }

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final CropRules crop;
    private final Reason reason;

    public CustomCropRefusedEvent(Player player, CropRules crop, Reason reason) {
        this.player = player;
        this.crop = crop;
        this.reason = reason;
    }

    public Player player() {
        return player;
    }

    public CropRules crop() {
        return crop;
    }

    public Reason reason() {
        return reason;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
