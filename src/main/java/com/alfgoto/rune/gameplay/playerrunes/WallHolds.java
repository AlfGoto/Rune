package com.alfgoto.rune.gameplay.playerrunes;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.bukkit.entity.Player;

/**
 * Who is holding a wall right now (Wall Climb, docs/jobs/agility/wall-climb.md). Only the player's own game sees a
 * ladder there, so the server's {@code isClimbing()} says no: whoever needs to treat the wall as a ladder asks here.
 */
public final class WallHolds {

    private final Set<UUID> holding = new HashSet<>();

    public void start(Player player) {
        holding.add(player.getUniqueId());
    }

    public void end(Player player) {
        holding.remove(player.getUniqueId());
    }

    public boolean holding(Player player) {
        return holding.contains(player.getUniqueId());
    }
}
