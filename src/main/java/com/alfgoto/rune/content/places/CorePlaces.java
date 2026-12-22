package com.alfgoto.rune.content.places;

import com.alfgoto.rune.gameplay.places.Place;
import com.alfgoto.rune.gameplay.places.PlaceRegistry;

/**
 * The Places named in {@code docs/jobs/mining.md} and {@code docs/jobs/woodcutting.md}
 * that are decided so far. More are added when their Job content is built.
 */
public final class CorePlaces {

    private CorePlaces() {}

    public static void registerAll(PlaceRegistry registry) {
        registry.register(Place.biome("lush_caves", "minecraft:lush_caves"));
        registry.register(Place.biome("taiga", "minecraft:taiga", "minecraft:snowy_taiga"));
        registry.register(Place.biome(
                "birch_forest", "minecraft:birch_forest", "minecraft:old_growth_birch_forest"));
        // The biome key is not checked on a running 26.3 server: confirm it with /rune where.
        registry.register(Place.biome("dappled_forest", "minecraft:dappled_forest"));
        registry.register(Place.biome(
                "jungle", "minecraft:jungle", "minecraft:sparse_jungle", "minecraft:bamboo_jungle"));
        registry.register(Place.biome("crimson_forest", "minecraft:crimson_forest"));
        registry.register(Place.biome("warped_forest", "minecraft:warped_forest"));
        registry.register(Place.biome(
                "savanna", "minecraft:savanna", "minecraft:savanna_plateau", "minecraft:windswept_savanna"));
        registry.register(Place.biome("cherry_grove", "minecraft:cherry_grove"));
        registry.register(Place.biome(
                "mountains",
                "minecraft:meadow",
                "minecraft:grove",
                "minecraft:snowy_slopes",
                "minecraft:jagged_peaks",
                "minecraft:frozen_peaks",
                "minecraft:stony_peaks",
                "minecraft:windswept_hills",
                "minecraft:windswept_gravelly_hills"));
        registry.register(Place.biome(
                "ocean",
                "minecraft:ocean",
                "minecraft:deep_ocean",
                "minecraft:warm_ocean",
                "minecraft:lukewarm_ocean",
                "minecraft:deep_lukewarm_ocean",
                "minecraft:cold_ocean",
                "minecraft:deep_cold_ocean",
                "minecraft:frozen_ocean",
                "minecraft:deep_frozen_ocean"));
        registry.register(Place.biome(
                "nether",
                "minecraft:nether_wastes",
                "minecraft:soul_sand_valley",
                "minecraft:crimson_forest",
                "minecraft:warped_forest",
                "minecraft:basalt_deltas"));
        registry.register(Place.biome("swamp", "minecraft:swamp", "minecraft:mangrove_swamp"));
        registry.register(Place.biome("pale_garden", "minecraft:pale_garden"));
        registry.register(Place.biome(
                "end",
                "minecraft:the_end",
                "minecraft:end_highlands",
                "minecraft:end_midlands",
                "minecraft:small_end_islands",
                "minecraft:end_barrens"));
        registry.register(Place.biome("dark_forest", "minecraft:dark_forest"));
        registry.register(Place.biome("deep_dark", "minecraft:deep_dark"));
        // Excavation Places (docs/jobs/excavation.md).
        registry.register(Place.biome("beach", "minecraft:beach", "minecraft:snowy_beach"));
        registry.register(Place.biome(
                "desert",
                "minecraft:desert",
                "minecraft:badlands",
                "minecraft:eroded_badlands",
                "minecraft:wooded_badlands"));
        registry.register(Place.biome("frozen_peaks", "minecraft:frozen_peaks"));
        registry.register(Place.biome("soul_sand_valley", "minecraft:soul_sand_valley"));
        // Fishing Spot cave biomes (docs/jobs/fishing.md), with lush_caves and deep_dark.
        registry.register(Place.biome("dripstone_caves", "minecraft:dripstone_caves"));
        registry.register(Place.biome("sulfur_caves", "minecraft:sulfur_caves"));
        // Farming Place (docs/jobs/farming.md). The Mushroom Hoe was removed in 1.1 (D1).
        registry.register(Place.biome("mushroom_fields", "minecraft:mushroom_fields"));
        registry.register(Place.structure("mineshaft", "minecraft:mineshaft", "minecraft:mineshaft_mesa"));
    }
}
