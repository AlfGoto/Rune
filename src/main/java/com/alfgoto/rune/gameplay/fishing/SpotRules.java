package com.alfgoto.rune.gameplay.fishing;

import com.alfgoto.rune.gameplay.places.Place;
import com.alfgoto.rune.gameplay.places.PlaceRegistry;
import java.util.Optional;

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
        if (!isLoaded(world, x, z)) {
            return Optional.empty();
        }
        SpotFamily family = isCaveBiome(world.biomeAt(x, y, z)) ? SpotFamily.CAVE : SpotFamily.OCEAN;
        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                if (!world.isOpen(x + dx, y + 1, z + dz)
                        // Outside the cave biomes, underground water does not count.
                        || (family != SpotFamily.CAVE && !world.isSurface(x + dx, y, z + dz))) {
                    return Optional.empty();
                }
                for (int depth = 0; depth < DEPTH; depth++) {
                    if (!world.isLiquid(x + dx, y - depth, z + dz, family.liquid())) {
                        return Optional.empty();
                    }
                }
            }
        }
        return Optional.of(family);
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
