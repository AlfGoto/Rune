package com.alfgoto.rune.gameplay.fishing;

import org.bukkit.Location;
import org.bukkit.World;

/** One living Fishing Spot, shared by every player. {@code x, y, z} is the middle block of its surface. */
public final class FishingSpot {

    private final World world;
    private final int x;
    private final int y;
    private final int z;
    private final SpotFamily family;
    private long endsAt;

    /** It is a Golden Spot until this tick (0 = never was). */
    private long goldenUntil;

    /** Last server tick a player was near, and last tick its particles were drawn. */
    long seenAt;

    long drawnAt = -1;

    /** No other spot near this one starts before this tick. */
    long quietUntil;

    FishingSpot(World world, int x, int y, int z, SpotFamily family, long endsAt) {
        this.world = world;
        this.x = x;
        this.y = y;
        this.z = z;
        this.family = family;
        this.endsAt = endsAt;
    }

    public SpotFamily family() {
        return family;
    }

    /** The server tick it disappears at. */
    public long endsAt() {
        return endsAt;
    }

    /** True while this is a Golden Spot. */
    boolean isGolden(long now) {
        return now < goldenUntil;
    }

    /** Turns it gold until {@code until}. It then ends at {@code end}, never before the gold does. */
    void turnGolden(long until, long end) {
        goldenUntil = until;
        endsAt = Math.max(until, end);
    }

    /** The middle of the spot, on the water. */
    public Location center() {
        return new Location(world, x + 0.5, y + 0.9, z + 0.5);
    }

    /** True when this location (a bobber) is in the spot. */
    public boolean contains(Location at) {
        return world.equals(at.getWorld())
                && Math.abs(at.getBlockX() - x) <= SpotRules.RADIUS
                && Math.abs(at.getBlockZ() - z) <= SpotRules.RADIUS
                // A bobber floats at the top of the surface block and dips when a fish bites.
                && at.getY() >= y - 0.5
                && at.getY() < y + 1.5;
    }

    /** True when the area of a spot centred on this block would share blocks with this one. */
    boolean overlaps(World other, int otherX, int otherY, int otherZ) {
        return world.equals(other)
                && Math.abs(otherX - x) < SpotRules.SIZE
                && Math.abs(otherZ - z) < SpotRules.SIZE
                && Math.abs(otherY - y) < SpotRules.DEPTH;
    }

    World world() {
        return world;
    }

    int x() {
        return x;
    }

    int y() {
        return y;
    }

    int z() {
        return z;
    }
}
