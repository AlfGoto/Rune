package com.alfgoto.rune.gameplay.weapons;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;

/**
 * A light ring of dust particles on the ground that shows the reach of something placed (the sword Turret now, the
 * bow Turret with radius 16 later). One call = one draw of {@code count} particles; the caller decides how often
 * (one {@code Heartbeat} subscription, no task per ring). Everyone near sees it (world particles).
 */
public final class AreaRing {

    private AreaRing() {}

    /** The {@code count} points of a ring: x and z offsets from the center, turned by {@code rotation} radians. */
    public static double[][] points(double radius, int count, double rotation) {
        int n = Math.max(0, count);
        double[][] points = new double[n][2];
        for (int i = 0; i < n; i++) {
            double angle = rotation + 2 * Math.PI * i / n;
            points[i][0] = Math.cos(angle) * radius;
            points[i][1] = Math.sin(angle) * radius;
        }
        return points;
    }

    /** Draws the ring at {@code center} (a little above the ground). {@code rotation} turns it a bit each draw. */
    public static void draw(Location center, double radius, int count, double rotation, Color color) {
        World world = center.getWorld();
        if (world == null) {
            return;
        }
        Particle.DustOptions dust = new Particle.DustOptions(color, 1f);
        for (double[] offset : points(radius, count, rotation)) {
            world.spawnParticle(
                    Particle.DUST, center.getX() + offset[0], center.getY() + 0.15, center.getZ() + offset[1],
                    1, 0, 0, 0, 0, dust);
        }
    }
}
