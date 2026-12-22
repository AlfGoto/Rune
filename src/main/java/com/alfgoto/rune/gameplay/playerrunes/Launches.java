package com.alfgoto.rune.gameplay.playerrunes;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.bukkit.entity.Player;

/**
 * Who is being launched straight up right now (Take-off, docs/jobs/agility.md). Whoever pushes the player says when
 * the climb starts and ends. {@link DashGlide} does nothing meanwhile: the climb would overwrite its boost.
 */
public final class Launches {

    private final Set<UUID> climbing = new HashSet<>();

    public void start(Player player) {
        climbing.add(player.getUniqueId());
    }

    public void end(Player player) {
        climbing.remove(player.getUniqueId());
    }

    public boolean climbing(Player player) {
        return climbing.contains(player.getUniqueId());
    }
}
