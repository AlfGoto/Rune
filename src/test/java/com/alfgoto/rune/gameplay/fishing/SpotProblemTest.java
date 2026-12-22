package com.alfgoto.rune.gameplay.fishing;

import static com.alfgoto.rune.gameplay.fishing.FakeSpotWorld.SEA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.content.places.CorePlaces;
import com.alfgoto.rune.gameplay.places.PlaceRegistry;
import java.util.Optional;
import java.util.Random;
import org.bukkit.Location;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Why a spot cannot be made where a player targets (Chum), and that {@code create} agrees. */
class SpotProblemTest {

    private static final SpotSettings SETTINGS = new SpotSettings(1, 32, 4, 20, 8, 16, 16, 60, 60, 10, 180, 5, 3, 6, 1);

    private WorldMock world;
    private PlayerMock player;
    private final FakeSpotWorld water = new FakeSpotWorld();
    private FishingSpots spots;

    @BeforeEach
    void setUp() {
        ServerMock server = MockBukkit.mock();
        world = server.addSimpleWorld("sea");
        player = server.addPlayer();
        player.teleport(at(0, SEA + 1, 0));
        PlaceRegistry places = new PlaceRegistry();
        CorePlaces.registerAll(places);
        spots = new FishingSpots(places, SETTINGS, w -> water, server::getOnlinePlayers, () -> 1000, new Random(1));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private Location at(int x, int y, int z) {
        return new Location(world, x, y, z);
    }

    private void expect(SpotProblem problem, Location target) {
        assertEquals(Optional.of(problem), spots.problemAt(target));
        assertTrue(spots.create(player, target).isEmpty());
    }

    @Test
    void noWater() {
        expect(SpotProblem.NO_WATER, at(10, SEA, 10));
    }

    @Test
    void aSmallPuddle() {
        water.pool(10, 11, 10, 11, 2);
        expect(SpotProblem.TOO_SMALL, at(10, SEA, 10));
    }

    @Test
    void shallowWater() {
        water.pool(9, 11, 9, 11, 1);
        expect(SpotProblem.TOO_SHALLOW, at(10, SEA, 10));
    }

    @Test
    void coveredWater() {
        water.pool(9, 11, 9, 11, 2);
        water.cover(10, 10);
        expect(SpotProblem.COVERED, at(10, SEA, 10));
    }

    @Test
    void undergroundOutsideACave() {
        water.pool(9, 11, 9, 11, 2);
        water.underground = true;
        expect(SpotProblem.UNDERGROUND, at(10, SEA, 10));
    }

    @Test
    void aValidPlaceHasNoProblemAndTheSecondTimeItIsTaken() {
        water.pool(9, 11, 9, 11, 2);
        Location target = at(10, SEA - 1, 10);
        assertEquals(Optional.empty(), spots.problemAt(target));
        assertTrue(spots.create(player, target).isPresent());
        expect(SpotProblem.TAKEN, target);
    }

    @Test
    void anUnloadedColumnIsNeverRead() {
        water.pool(9, 11, 9, 11, 2);
        water.loadedMaxX = 5;
        expect(SpotProblem.NO_WATER, at(10, SEA, 10));
    }
}
