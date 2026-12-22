package com.alfgoto.rune.gameplay.fishing;

import com.alfgoto.rune.gameplay.places.Place;
import com.alfgoto.rune.gameplay.places.PlaceRegistry;
import java.util.Optional;
import java.util.function.BiPredicate;

/**
 * Where a Fishing Spot may be: {@value #SIZE}×{@value #SIZE} blocks of liquid, {@value #DEPTH} deep, open air above,
 * in a cave biome or at the surface of the Overworld. A position is the middle block of the surface layer.
 */
final class SpotRules {

    static final int SIZE = 3;
    static final int DEPTH = 2;
    static final int RADIUS = SIZE / 2;

    private final PlaceRegistry places;

    SpotRules(PlaceRegistry places) {
        this.places = places;
    }

    /** The family of the spot that may be centred here, or empty. */
    Optional<SpotFamily> familyAt(SpotWorld world, int x, int y, int z) {
        if (!isLoaded(world, x, z) || problemAt(world, x, y, z).isPresent()) {
            return Optional.empty();
        }
        return Optional.of(family(world, x, y, z));
    }

    /**
     * The first rule a spot centred here breaks, or empty when it may be there. Only for a loaded area. The whole
     * area is checked rule by rule, in the order of {@link SpotProblem}.
     */
    Optional<SpotProblem> problemAt(SpotWorld world, int x, int y, int z) {
        SpotFamily family = family(world, x, y, z);
        if (!everyColumn(x, z, (cx, cz) -> world.isLiquid(cx, y, cz, family.liquid()))) {
            return Optional.of(SpotProblem.TOO_SMALL);
        }
        for (int depth = 1; depth < DEPTH; depth++) {
            int below = y - depth;
            if (!everyColumn(x, z, (cx, cz) -> world.isLiquid(cx, below, cz, family.liquid()))) {
                return Optional.of(SpotProblem.TOO_SHALLOW);
            }
        }
        if (!everyColumn(x, z, (cx, cz) -> world.isOpen(cx, y + 1, cz))) {
            return Optional.of(SpotProblem.COVERED);
        }
        // Outside the cave biomes, underground water does not count.
        if (family != SpotFamily.CAVE && !everyColumn(x, z, (cx, cz) -> world.isSurface(cx, y, cz))) {
            return Optional.of(SpotProblem.UNDERGROUND);
        }
        return Optional.empty();
    }

    private SpotFamily family(SpotWorld world, int x, int y, int z) {
        return isCaveBiome(world.biomeAt(x, y, z)) ? SpotFamily.CAVE : SpotFamily.OCEAN;
    }

    private static boolean everyColumn(int x, int z, BiPredicate<Integer, Integer> rule) {
        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                if (!rule.test(x + dx, z + dz)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** True when every column of the area is loaded. */
    boolean isLoaded(SpotWorld world, int x, int z) {
        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                if (!world.isLoaded(x + dx, z + dz)) {
                    return false;
                }
            }
        }
        return true;
    }

    private boolean isCaveBiome(String biome) {
        return places.all().stream()
                .anyMatch(place -> place.kind() == Place.Kind.BIOME
                        && place.keys().contains(biome)
                        && SpotFamily.CAVE.places().contains(place.id()));
    }
}
