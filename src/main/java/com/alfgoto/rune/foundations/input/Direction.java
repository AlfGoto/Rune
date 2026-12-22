package com.alfgoto.rune.foundations.input;

import org.bukkit.util.Vector;

/** A movement key: forward, back, left or right. */
public enum Direction {
    FORWARD(1, 0),
    BACK(-1, 0),
    LEFT(0, -1),
    RIGHT(0, 1);

    private final int ahead;
    private final int side;

    Direction(int ahead, int side) {
        this.ahead = ahead;
        this.side = side;
    }

    /** The flat unit vector this key moves towards, for a player looking at {@code yaw} degrees. */
    public Vector heading(float yaw) {
        double radians = Math.toRadians(yaw);
        double sin = Math.sin(radians);
        double cos = Math.cos(radians);
        // Yaw 0 looks south (+Z): forward is (-sin, cos), right is (-cos, -sin).
        return new Vector(-sin * ahead - cos * side, 0, cos * ahead - sin * side);
    }
}
