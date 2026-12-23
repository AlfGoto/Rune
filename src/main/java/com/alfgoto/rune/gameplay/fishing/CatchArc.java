package com.alfgoto.rune.gameplay.fishing;

import org.bukkit.Location;
import org.bukkit.util.Vector;

/** How a catch flies from the bobber to its player. */
final class CatchArc {

    private CatchArc() {}

    /** The vanilla velocity of a fished item. */
    static Vector velocity(Location from, Location player) {
        Vector to = player.toVector().subtract(from.toVector());
        return new Vector(to.getX() * 0.1, to.getY() * 0.1 + Math.sqrt(to.length()) * 0.08, to.getZ() * 0.1);
    }
}
