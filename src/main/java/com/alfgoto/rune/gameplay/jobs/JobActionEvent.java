package com.alfgoto.rune.gameplay.jobs;

import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Fired after a player performs a Job Action that gave Job XP (e.g. a natural block broken).
 * Unlike {@link JobXpListener}, it is not fired for XP from rewards, so Quests count only real actions.
 */
public final class JobActionEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final Job job;
    private final double xp;
    private final @Nullable Block block;
    private final @Nullable ItemStack tool;
    private final @Nullable Location spot;
    private final @Nullable EntityType mob;
    private final boolean fullXp;
    private final double killShare;
    private final @Nullable MovementMode movementMode;
    private final double distance;
    private final @Nullable Catch caught;

    public JobActionEvent(Player player, Job job) {
        this(player, job, 0, (Block) null, null);
    }

    /** A block action with no XP info (xp = 0). */
    public JobActionEvent(Player player, Job job, @Nullable Block block, @Nullable ItemStack tool) {
        this(player, job, 0, block, tool);
    }

    /**
     * A block action: {@code xp} is the Job XP it gave, {@code block} the broken block,
     * {@code tool} the item held in the main hand.
     */
    public JobActionEvent(Player player, Job job, double xp, @Nullable Block block, @Nullable ItemStack tool) {
        this.player = player;
        this.job = job;
        this.xp = xp;
        this.block = block;
        this.tool = tool;
        this.spot = null;
        this.mob = null;
        this.fullXp = true;
        this.killShare = 0;
        this.movementMode = null;
        this.distance = 0;
        this.caught = null;
    }

    private JobActionEvent(
            Player player,
            Job job,
            double xp,
            Location spot,
            MovementMode movementMode,
            double distance,
            boolean fullXp) {
        this.player = player;
        this.job = job;
        this.xp = xp;
        this.block = null;
        this.tool = null;
        this.spot = spot;
        this.mob = null;
        this.fullXp = fullXp;
        this.killShare = 0;
        this.movementMode = movementMode;
        this.distance = distance;
        this.caught = null;
    }

    private JobActionEvent(
            Player player, Job job, double xp, Location spot, @Nullable ItemStack tool, Catch caught) {
        this.player = player;
        this.job = job;
        this.xp = xp;
        this.block = null;
        this.tool = tool;
        this.spot = spot;
        this.mob = null;
        this.fullXp = true;
        this.killShare = 0;
        this.movementMode = null;
        this.distance = 0;
        this.caught = caught;
    }

    private JobActionEvent(
            Player player,
            Job job,
            double xp,
            Location spot,
            @Nullable ItemStack tool,
            @Nullable EntityType mob,
            boolean fullXp,
            double killShare) {
        this.player = player;
        this.job = job;
        this.xp = xp;
        this.block = null;
        this.tool = tool;
        this.spot = spot;
        this.mob = mob;
        this.fullXp = fullXp;
        this.killShare = killShare;
        this.movementMode = null;
        this.distance = 0;
        this.caught = null;
    }

    /**
     * A catch in a Fishing Spot: {@code caught} is what came out of the water and gave {@code xp} Job XP,
     * {@code spot} where the bobber was, {@code rod} the fishing rod used.
     */
    public static JobActionEvent caught(
            Player player, Job job, double xp, Location spot, @Nullable ItemStack rod, Catch caught) {
        return new JobActionEvent(player, job, xp, spot, rod, caught);
    }

    /** What was fished up, or null when the action is not a catch. */
    public @Nullable Catch caught() {
        return caught;
    }

    /**
     * Movement: {@code distance} blocks moved in {@code mode} gave {@code xp} Job XP. {@code spot} is where the player
     * is at the end of it. Fired once per group of blocks, not per step. {@code fullXp} is false when the player stayed
     * in a small area and got less XP: Quests ignore that distance. No event at all when it gave 0 XP.
     */
    public static JobActionEvent movement(
            Player player, Job job, double xp, Location spot, MovementMode mode, double distance, boolean fullXp) {
        return new JobActionEvent(player, job, xp, spot, mode, distance, fullXp);
    }

    /**
     * A kill: {@code xp} is the Job XP it gave, {@code spot} where the mob died, {@code weapon} the main-hand item,
     * {@code mob} its type. {@code fullXp} is false when the kill gave reduced XP (spawner mob or repeated
     * kills in one spot): Quests ignore those. {@code killShare} is how much of a full kill it is (1 = full, less for
     * spawner and repeated kills, whatever the mob): weapon Mastery counts it.
     */
    public static JobActionEvent kill(
            Player player,
            Job job,
            double xp,
            Location spot,
            @Nullable ItemStack weapon,
            @Nullable EntityType mob,
            boolean fullXp,
            double killShare) {
        return new JobActionEvent(player, job, xp, spot, weapon, mob, fullXp, killShare);
    }

    /** How the player moved, or null when the action is not movement. */
    public @Nullable MovementMode movementMode() {
        return movementMode;
    }

    /** The blocks moved; 0 when the action is not movement. */
    public double distance() {
        return distance;
    }

    /** The type of the mob that was killed, or null when the action is not a kill. */
    public @Nullable EntityType mob() {
        return mob;
    }

    /**
     * False when the action gave reduced XP: a kill from a spawner or repeated in one spot, or movement in a small area.
     * Always true for other actions.
     */
    public boolean fullXp() {
        return fullXp;
    }

    /** The share of a full kill (see {@link #kill}); 0 when the action is not a kill. */
    public double killShare() {
        return killShare;
    }

    /** Job XP the action gave (0 when unknown). */
    public double xp() {
        return xp;
    }

    /** Where the action happened (the block's center, where a mob died, or the bobber), or null when unknown. */
    public @Nullable Location location() {
        if (spot != null) {
            return spot.clone();
        }
        return block == null ? null : block.getLocation().add(0.5, 0.5, 0.5);
    }

    /** The block that was broken, or null when the action is not a block break. */
    public @Nullable Block block() {
        return block;
    }

    /** The item held in the main hand (for a catch: the rod, in either hand), or null when unknown. */
    public @Nullable ItemStack tool() {
        return tool;
    }

    public Player player() {
        return player;
    }

    public Job job() {
        return job;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
