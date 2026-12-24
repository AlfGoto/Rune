package com.alfgoto.rune.content.items;

import com.alfgoto.rune.gameplay.weapons.LaserShot;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Fired once after a wand shot, however many beams it had: what each beam hit. For wand Traits that act on a shot or
 * where its beams land.
 */
final class WandShotEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final List<LaserShot.Beam> beams;

    WandShotEvent(Player player, List<LaserShot.Beam> beams) {
        this.player = player;
        this.beams = List.copyOf(beams);
    }

    Player player() {
        return player;
    }

    /** The beams of the shot, the one where the player looks first. */
    List<LaserShot.Beam> beams() {
        return beams;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }
}
