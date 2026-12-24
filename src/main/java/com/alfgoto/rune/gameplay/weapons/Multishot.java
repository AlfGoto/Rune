package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.effects.Stacking;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleSupplier;
import java.util.stream.IntStream;
import org.bukkit.util.Vector;

/**
 * Multishot maths (docs/jobs/combat-archery/multishot-cone.md): Rank N = N extra projectiles, spread in a round cone
 * around the base shot ({@link #cone}). Pure; the arrows are spawned by {@link MultishotListener}.
 */
public final class Multishot {

    /** Effect id of the Multishot Rune. */
    public static final String EFFECT = "multishot";

    /** The turn between two shots of the sunflower spiral, in degrees: no two shots ever line up. */
    private static final double GOLDEN_ANGLE = 180 * (3 - Math.sqrt(5));

    private Multishot() {}

    /** How many extra projectiles the Runes in {@code sources} add (0 when there is no Multishot). */
    public static int extra(List<Stacking.Source> sources) {
        return Math.max(0, (int) Math.round(Stacking.total(EFFECT, sources)));
    }

    /**
     * How far from the aim the cone of {@code count} extra shots goes, in degrees: {@code stepDegrees} wider for every
     * {@code shotsPerStep} shots.
     */
    public static double coneDegrees(int count, double stepDegrees, int shotsPerStep) {
        return Math.ceilDiv(count, shotsPerStep) * stepDegrees;
    }

    /** The turn of one volley's cone, in degrees: random, so two volleys never look the same. */
    public static double randomTurn() {
        return ThreadLocalRandom.current().nextDouble(360);
    }

    /**
     * The directions of the {@code count} extra shots of one volley, in a round cone of {@code degrees} around
     * {@code aim}: a sunflower spiral (evenly filled, the base shot keeps the middle), turned {@code turnDegrees}
     * around the aim. It turns around the aim itself, so it stays round when looking up or down. Same length as
     * {@code aim}.
     */
    public static List<Vector> cone(Vector aim, int count, double degrees, double turnDegrees) {
        Vector forward = aim.clone().normalize();
        Vector level = forward.getCrossProduct(new Vector(0, 1, 0));
        // Looking straight up or down: any level direction is "right".
        Vector right = level.lengthSquared() < 1e-9 ? new Vector(1, 0, 0) : level.normalize();
        Vector up = right.getCrossProduct(forward);
        return IntStream.range(0, count)
                .mapToObj(i -> {
                    double around = Math.toRadians(turnDegrees + i * GOLDEN_ANGLE);
                    // The square root: as many shots per area near the middle as near the edge.
                    double off = Math.toRadians(degrees * Math.sqrt((i + 1.0) / count));
                    Vector side = right.clone()
                            .multiply(Math.cos(around))
                            .add(up.clone().multiply(Math.sin(around)));
                    return forward.clone()
                            .multiply(Math.cos(off))
                            .add(side.multiply(Math.sin(off)))
                            .multiply(aim.length());
                })
                .toList();
    }

    /**
     * {@code count} random directions in a round cone of {@code degrees} (the half width) around {@code aim}: each one
     * takes any spot of the cone, so they may overlap. {@code random} gives numbers in [0, 1). Same length as {@code aim}.
     */
    public static List<Vector> randomCone(
            Vector aim, int count, double degrees, DoubleSupplier random) {
        Vector forward = aim.clone().normalize();
        Vector level = forward.getCrossProduct(new Vector(0, 1, 0));
        Vector right = level.lengthSquared() < 1e-9 ? new Vector(1, 0, 0) : level.normalize();
        Vector up = right.getCrossProduct(forward);
        return IntStream.range(0, count)
                .mapToObj(i -> {
                    double around = Math.toRadians(random.getAsDouble() * 360);
                    double off = Math.toRadians(degrees * Math.sqrt(random.getAsDouble()));
                    Vector side = right.clone()
                            .multiply(Math.cos(around))
                            .add(up.clone().multiply(Math.sin(around)));
                    return forward.clone()
                            .multiply(Math.cos(off))
                            .add(side.multiply(Math.sin(off)))
                            .multiply(aim.length());
                })
                .toList();
    }

    /**
     * Flat fan (degrees) of extra copy {@code index} (0-based), only for the Boomerang: the copies alternate right and
     * left of the base one, each pair {@code stepDegrees} wider. Projectiles use {@link #cone}.
     */
    public static double yawOffset(int index, double stepDegrees) {
        int ring = index / 2 + 1;
        return (index % 2 == 0 ? 1 : -1) * ring * stepDegrees;
    }
}
