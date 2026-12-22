package com.alfgoto.rune.gameplay.fishing;

import java.util.Set;
import org.bukkit.Material;

/**
 * A family of Fishing Spots: where it appears and the liquid it needs ({@code docs/jobs/fishing.md}).
 */
public enum SpotFamily {
    /** Any surface water of the Overworld: oceans, rivers, lakes. */
    OCEAN("ocean", Material.WATER, Set.of()),
    /** Water of the cave biomes, underground too. */
    CAVE("cave", Material.WATER, Set.of("lush_caves", "dripstone_caves", "deep_dark", "sulfur_caves")),
    /** Lava of the Nether biomes. Fishing in it needs the {@code lava_fishing} effect ({@link LavaBobbers}). */
    NETHER("nether", Material.LAVA, Set.of("nether"));

    private final String id;
    private final Material liquid;
    private final Set<String> places;

    SpotFamily(String id, Material liquid, Set<String> places) {
        this.id = id;
        this.liquid = liquid;
        this.places = places;
    }

    public String id() {
        return id;
    }

    /** The liquid a spot of this family needs. */
    public Material liquid() {
        return liquid;
    }

    /** Ids of the biome Places of this family. None for the surface family: it takes any biome. */
    public Set<String> places() {
        return places;
    }
}
