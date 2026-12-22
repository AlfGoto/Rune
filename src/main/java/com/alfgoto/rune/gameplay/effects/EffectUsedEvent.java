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
    private final List<Location> path;

    public EffectUsedEvent(Player player, String effectId, Location center, List<Block> blocks, double radius) {
        this(player, effectId, center, blocks, radius, List.of());
    }

    private EffectUsedEvent(
            Player player,
            String effectId,
            Location center,
            List<Block> blocks,
            double radius,
            List<Location> path) {
        this.player = player;
        this.effectId = effectId;
        this.center = center.clone();
        this.blocks = List.copyOf(blocks);
        this.radius = radius;
        this.path = path.stream().map(Location::clone).toList();
    }

    /**
     * An effect that follows a line (a laser beam): {@link #path()} is its points, the last one is also the
     * {@link #center()}, and {@code length} is its {@link #radius()}. A fall ({@code Impact}) is a line too: its
     * radius is then the reach of the impact.
     */
    public static void fireAlong(Player player, String effectId, List<Location> path, double length) {
        Location end = path.get(path.size() - 1);
        Bukkit.getPluginManager()
                .callEvent(new EffectUsedEvent(player, effectId, end, List.of(), length, path));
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

    public List<Block> blocks() {
        return blocks;
    }

    public double radius() {
        return radius;
    }

    /** The points of a line effect, in order; empty for the other effects. */
    public List<Location> path() {
        return path.stream().map(Location::clone).toList();
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }
}
