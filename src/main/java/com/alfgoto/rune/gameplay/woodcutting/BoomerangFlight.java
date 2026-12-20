package com.alfgoto.rune.gameplay.woodcutting;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import org.bukkit.util.Vector;

/**
 * The flight of a thrown sword-like weapon (docs/jobs/combat-archery.md, Q17), as pure maths so it can be tested.
 * The trip out ends at the <b>first mob</b> it meets (that mob is a hit), at a solid block, or at the range. On the way
 * back every mob it passes through is a hit, each at most once per flight back. {@code T} is the mob type.
 */
public final class BoomerangFlight<T> {

    /** One tick of the flight: where the weapon is, who it hits now, and whether it is back in the hand. */
    public record Step<T>(Vector position, List<T> hits, boolean done) {}

    private final Vector direction;
    private final double range;
    private final double speed;
    private final double catchDistance;
    private final Set<T> hitBack = new HashSet<>();
    private Vector position;
    private double travelled;
    private boolean returning;

    public BoomerangFlight(Vector start, Vector direction, double range, double speed, double catchDistance) {
        this.position = start.clone();
        this.direction = direction.clone().normalize();
        this.range = range;
        this.speed = speed;
        this.catchDistance = catchDistance;
    }

    public boolean isReturning() {
        return returning;
    }

    /**
     * Moves one tick. {@code near} gives the mobs close to a point; {@code blocked} says if a point is inside a
     * solid block; {@code player} is where the weapon flies back to.
     */
    public Step<T> step(Vector player, Function<Vector, Collection<T>> near, Predicate<Vector> blocked) {
        if (!returning) {
            Vector next = position.clone().add(direction.clone().multiply(speed));
            if (blocked.test(next)) {
                returning = true;
                return new Step<>(position, List.of(), false);
            }
            position = next;
            travelled += speed;
            Collection<T> close = near.apply(position);
            if (!close.isEmpty()) {
                returning = true;
                return new Step<>(position, List.of(close.iterator().next()), false);
            }
            if (travelled >= range) {
                returning = true;
            }
            return new Step<>(position, List.of(), false);
        }
        Vector to = player.clone().subtract(position);
        double left = to.length();
        if (left <= catchDistance) {
            return new Step<>(position, List.of(), true);
        }
        position = position.clone().add(to.multiply(Math.min(speed, left) / left));
        List<T> hits = new ArrayList<>();
        for (T mob : near.apply(position)) {
            if (hitBack.add(mob)) {
                hits.add(mob);
            }
        }
        return new Step<>(position, hits, false);
    }
}
