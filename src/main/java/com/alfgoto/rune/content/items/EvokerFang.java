package com.alfgoto.rune.content.items;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.EvokerFangs;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;
import org.jspecify.annotations.Nullable;

/** What the fang Relics share (Evoker's Hatchet, Worldfeller): the flat aim and the fangs that run on the ground. */
final class EvokerFang {

    private EvokerFang() {}

    /** Where the player looks, flat and of length 1; null when they look straight up or down with no heading. */
    static @Nullable Vector flatAim(Player player) {
        Vector direction = player.getEyeLocation().getDirection().setY(0);
        if (direction.lengthSquared() < 1.0E-6) {
            direction = player.getLocation().getDirection().setY(0);
        }
        return direction.lengthSquared() < 1.0E-6 ? null : direction.normalize();
    }

    /** One fang of the player on the ground near {@code point}, {@code delayTicks} later. */
    static void spawn(Plugin plugin, Player player, Location point, long delayTicks) {
        Location at = ground(point);
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            World world = at.getWorld();
            if (world != null) {
                world.spawn(at, EvokerFangs.class, fangs -> fangs.setOwner(player));
            }
        }, delayTicks);
    }

    /** The first air block above solid ground near the point (2 up, 3 down), or the point itself. */
    private static Location ground(Location point) {
        Block block = point.getBlock();
        for (int dy = 2; dy >= -3; dy--) {
            Block candidate = block.getRelative(0, dy, 0);
            if (candidate.getType().isAir() && candidate.getRelative(0, -1, 0).getType().isSolid()) {
                return candidate.getLocation().add(0.5, 0, 0.5);
            }
        }
        return point;
    }
}
