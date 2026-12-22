package com.alfgoto.rune.gameplay.fishing;

import java.util.Set;
import org.bukkit.Material;

/**
 * A family of Fishing Spots: the Places (biomes) where it appears and the liquid it needs
 * ({@code docs/jobs/fishing.md}). The Nether family (lava) comes with lava fishing.
 */
public enum SpotFamily {
    OCEAN("ocean", Material.WATER, Set.of("ocean")),
    CAVE("cave", Material.WATER, Set.of("lush_caves", "dripstone_caves", "deep_dark", "sulfur_caves"));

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

    /** Ids of the biome Places of this family. */
    public Set<String> places() {
        return places;
    }
}
