package com.alfgoto.rune.gameplay.bearers;

import org.bukkit.entity.EntityType;
import org.bukkit.entity.Mob;

/**
 * What one Rune does when a Rune Bearer carries it (docs/rune-bearers.md): which mobs, and what it does to players.
 * One class and one module per Rune, added with {@link RuneBearers#add}. No list to edit. Its effects only hurt
 * players.
 */
public interface BearerAbility {

    /** The id of the Rune in the {@code RuneRegistry}. */
    String runeId();

    /** Whether this mob may carry it (never asked for a boss or a prop mob). */
    boolean canCarry(Mob mob);

    /** The mob {@code /rune debug bearer} spawns. */
    EntityType testMob();

    /** Ticks between two actions. */
    int periodTicks();

    /** One action of {@code bearer}, at {@code rank}. Called every {@link #periodTicks()} while it is loaded. */
    void act(Mob bearer, int rank);

    /** The Bearer is gone (death, despawn, unload, new mob): drop what the ability built for it. Default: nothing. */
    default void onRemoved(Mob bearer) {}
}
