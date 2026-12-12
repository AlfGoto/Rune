package com.alfgoto.rune.gameplay.runes;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Fired when a click Trait was refused because it is still recharging. Visuals shows the "is recharging" action bar.
 * Active Runes do not use it: they have their own one-line-per-click feedback ({@link ActiveRuneListener}).
 */
public final class CooldownBlockedEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final String key;
    private final double secondsLeft;
    private final ItemStack tool;

    public CooldownBlockedEvent(Player player, String key, double secondsLeft, ItemStack tool) {
        this.player = player;
        this.key = key;
        this.secondsLeft = secondsLeft;
        this.tool = tool.clone();
    }

    public Player player() {
        return player;
    }

    /** The cooldown key (see {@link CooldownService}). */
    public String key() {
        return key;
    }

    public double secondsLeft() {
        return secondsLeft;
    }

    /** The tool that was used. */
    public ItemStack tool() {
        return tool.clone();
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLERS;
    }
}
