package com.alfgoto.rune.gameplay.danger;

import com.alfgoto.rune.gameplay.places.WorldProbe;
import org.bukkit.Location;
import org.bukkit.World;

/**
 * Danger Level (D33): one number for a spot = a flat base per dimension (danger is everywhere) + distance from the
 * world spawn x the dimension's curve + a night bonus in the Overworld that does not apply underground. The base never
 * changes with the player.
 */
public final class DangerLevel {

    /** First tick of night in a Minecraft day. */
    private static final long NIGHT_START = 13000;

    /** First tick of the morning (night ends). */
    private static final long NIGHT_END = 23000;

    /** The dimensions that have their own curve. */
    public enum Dimension {
        OVERWORLD,
        NETHER,
        END
    }

    /** A Danger Level and its parts. */
    public record Breakdown(
            Dimension dimension,
            double distance,
            double base,
            double curve,
            double distancePart,
            boolean night,
            boolean underground,
            double nightPart,
            double total) {}

    private final DangerSettings settings;
    private final WorldProbe probe;

    public DangerLevel(DangerSettings settings, WorldProbe probe) {
        this.settings = settings;
        this.probe = probe;
    }

    /** The Danger Level where the location is. */
    public Breakdown at(Location location) {
        World world = location.getWorld();
        Dimension dimension = dimensionOf(world.getEnvironment());
        Location spawn = world.getSpawnLocation();
        double distance = Math.hypot(location.getX() - spawn.getX(), location.getZ() - spawn.getZ());
        long time = world.getTime();
        boolean night = time >= NIGHT_START && time < NIGHT_END;
        // Sky light only matters for the Overworld night bonus: skip the read otherwise.
        int skyLight = night && dimension == Dimension.OVERWORLD ? probe.skyLightAt(location) : 15;
        return compute(settings, dimension, distance, night, skyLight);
    }

    /** Pure math. {@code distance} is horizontal blocks from the world spawn. */
    public static Breakdown compute(
            DangerSettings settings, Dimension dimension, double distance, boolean night, int skyLight) {
        double curve =
                switch (dimension) {
                    case OVERWORLD -> settings.overworldCurve();
                    case NETHER -> settings.netherCurve();
                    case END -> settings.endCurve();
                };
        double base =
                switch (dimension) {
                    case OVERWORLD -> settings.overworldBase();
                    case NETHER -> settings.netherBase();
                    case END -> settings.endBase();
                };
        double distancePart = distance / settings.blocksPerLevel() * curve;
        // Underground only counts when it blocks a night bonus (Overworld, night).
        boolean overworldNight = night && dimension == Dimension.OVERWORLD;
        boolean underground = overworldNight && skyLight <= settings.undergroundSkyLight();
        boolean nightApplies = overworldNight && !underground;
        double nightPart = nightApplies ? settings.nightBonus() : 0;
        return new Breakdown(
                dimension,
                distance,
                base,
                curve,
                distancePart,
                nightApplies,
                underground,
                nightPart,
                base + distancePart + nightPart);
    }

    private static Dimension dimensionOf(World.Environment environment) {
        return switch (environment) {
            case NETHER -> Dimension.NETHER;
            case THE_END -> Dimension.END;
            default -> Dimension.OVERWORLD;
        };
    }
}
