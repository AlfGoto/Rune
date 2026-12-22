package com.alfgoto.rune.gameplay.fishing;

import static com.alfgoto.rune.gameplay.fishing.FakeSpotWorld.SEA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.content.places.CorePlaces;
import com.alfgoto.rune.gameplay.places.PlaceRegistry;
import java.util.List;
import java.util.Optional;
import org.bukkit.Material;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SpotRulesTest {

    private SpotRules rules;

    @BeforeEach
    void setUp() {
        PlaceRegistry places = new PlaceRegistry();
        CorePlaces.registerAll(places);
        rules = new SpotRules(places);
    }

    private Optional<SpotFamily> at(FakeSpotWorld world) {
        return rules.familyAt(world, 0, SEA, 0);
    }

    private static FakeSpotWorld smallPool() {
        return new FakeSpotWorld().pool(-1, 1, -1, 1, 2);
    }

    @Test
    void threeByThreeTwoDeepWorks() {
        assertEquals(Optional.of(SpotFamily.OCEAN), at(smallPool()));
    }

    @Test
    void smallerThanThreeByThreeDoesNot() {
        assertTrue(at(new FakeSpotWorld().pool(-1, 1, 0, 1, 2)).isEmpty());
    }

    @Test
    void oneDeepDoesNot() {
        assertTrue(at(new FakeSpotWorld().pool(-1, 1, -1, 1, 1)).isEmpty());
    }

    @Test
    void coveredWaterDoesNot() {
        FakeSpotWorld world = smallPool();
        world.cover(1, 1);
        assertTrue(at(world).isEmpty());
    }

    @Test
    void anySurfaceWaterOfTheOverworldIsOceanFamily() {
        FakeSpotWorld world = smallPool();
        for (String biome : List.of("ocean", "deep_frozen_ocean", "river", "frozen_river", "plains", "swamp")) {
            world.biome = "minecraft:" + biome;
            assertEquals(Optional.of(SpotFamily.OCEAN), at(world), biome);
        }
    }

    @Test
    void everyCaveBiome() {
        FakeSpotWorld world = smallPool();
        for (String biome : List.of("lush_caves", "dripstone_caves", "deep_dark", "sulfur_caves")) {
            world.biome = "minecraft:" + biome;
            assertEquals(Optional.of(SpotFamily.CAVE), at(world), biome);
        }
    }

    @Test
    void undergroundWaterOnlyCountsInACaveBiome() {
        FakeSpotWorld world = smallPool();
        world.underground = true;
        for (String biome : List.of("plains", "river", "ocean")) {
            world.biome = "minecraft:" + biome;
            assertTrue(at(world).isEmpty(), biome);
        }
        world.biome = "minecraft:lush_caves";
        assertEquals(Optional.of(SpotFamily.CAVE), at(world));
    }

    @Test
    void everyColumnMustSeeTheSky() {
        FakeSpotWorld world = smallPool();
        world.roof(1, 1);
        assertTrue(at(world).isEmpty());
    }

    @Test
    void noSurfaceWaterOutsideTheOverworld() {
        FakeSpotWorld world = smallPool();
        world.overworld = false;
        for (String biome : List.of("nether_wastes", "the_end")) {
            world.biome = "minecraft:" + biome;
            assertTrue(at(world).isEmpty(), biome);
        }
    }

    @Test
    void lavaOfEveryNetherBiome() {
        FakeSpotWorld world = smallPool();
        world.filledWith = Material.LAVA;
        world.overworld = false;
        for (String biome :
                List.of("nether_wastes", "soul_sand_valley", "crimson_forest", "warped_forest", "basalt_deltas")) {
            world.biome = "minecraft:" + biome;
            assertEquals(Optional.of(SpotFamily.NETHER), at(world), biome);
        }
    }

    @Test
    void lavaOutsideTheNetherDoesNot() {
        FakeSpotWorld world = smallPool();
        world.filledWith = Material.LAVA;
        for (String biome : List.of("plains", "lush_caves", "the_end")) {
            world.biome = "minecraft:" + biome;
            assertTrue(at(world).isEmpty(), biome);
        }
    }

    @Test
    void waterInANetherBiomeDoesNot() {
        FakeSpotWorld world = smallPool();
        world.biome = "minecraft:nether_wastes";
        assertTrue(at(world).isEmpty());
    }

    @Test
    void unloadedColumnDoesNotAndIsNeverRead() {
        FakeSpotWorld world = smallPool();
        world.loadedMaxX = 0;
        assertTrue(at(world).isEmpty());
        assertEquals(0, world.blockReads);
    }
}
