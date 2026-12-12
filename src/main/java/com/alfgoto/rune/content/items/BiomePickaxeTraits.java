package com.alfgoto.rune.content.items;

/**
 * Affinity effect ids once bound as Traits by biome tools. No kept item uses them since 1.1 (D1); the Affinity removal ticket deletes them. {@link BiomePickaxeRulesModule} registers the rules that say where each one applies. The ids start
 * with {@code trait_} so they never clash with an Affinity Rune of the same Place.
 */
public final class BiomePickaxeTraits {

    private BiomePickaxeTraits() {}

    public static final String AFFINITY_OCEAN = "trait_affinity_ocean";

    /** Affinity speed in every Place (always on). */
    public static final String AFFINITY_EVERYWHERE = "trait_affinity_everywhere";
}
