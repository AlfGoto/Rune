package com.alfgoto.rune.gameplay.effects;

import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Fired when an Active Rune or an area effect fires. Visuals plays one preset per {@link #effectId()}: one burst per
 * use, never one particle per block.
 *
 * <p>{@code radius} is the reach of the effect in blocks (0 when it has none). {@code blocks} are the blocks it
 * touches (may be empty). Fire it <b>before</b> the blocks change, so a preset can still read them.
 */
public final class EffectUsedEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final String effectId;
    private final Location center;
    private final List<Block> blocks;
    private final double radius;
    private final Location origin;

    public EffectUsedEvent(Player player, String effectId, Location center, List<Block> blocks, double radius) {
        this(player, effectId, center, blocks, radius, null);
    }

    /** Same, for an effect that does not start at the player ({@link #from()}): a beam shot by the Allay. */
    public EffectUsedEvent(
            Player player, String effectId, Location center, List<Block> blocks, double radius, Location origin) {
        this.origin = origin == null ? null : origin.clone();
        this.player = player;
        this.effectId = effectId;
        this.center = center.clone();
        this.blocks = List.copyOf(blocks);
        this.radius = radius;
    }

    /** Builds the event and calls it. */
    public static void fire(Player player, String effectId, Location center, List<Block> blocks, double radius) {
        Bukkit.getPluginManager().callEvent(new EffectUsedEvent(player, effectId, center, blocks, radius));
    }

    public Player player() {
        return player;
    }

    public String effectId() {
        return effectId;
    }

    public Location center() {
        return center.clone();
    }

    /** Where the effect starts (a beam): the player's eyes, unless something else fired it. */
    public Location from() {
        return origin == null ? player.getEyeLocation() : origin.clone();
    }

    public List<Block> blocks() {
        return blocks;
    }

    public double radius() {
        return radius;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }
}
