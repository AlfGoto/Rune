package com.alfgoto.rune.content.items;

/**
 * The Affinity effect ids that kept items still bind as Traits (the Ocean hoe, Yggdrasil, Demeter's Hoe, Gaia's
 * Shovel). {@link BiomePickaxeRulesModule} registers the rules that say where each one applies. The ids start
 * with {@code trait_} so they never clash with an Affinity Rune of the same Place.
 */
public final class BiomePickaxeTraits {

    private BiomePickaxeTraits() {}

    public static final String AFFINITY_OCEAN = "trait_affinity_ocean";

    /** Affinity speed in every Place (always on). */
    public static final String AFFINITY_EVERYWHERE = "trait_affinity_everywhere";
}
