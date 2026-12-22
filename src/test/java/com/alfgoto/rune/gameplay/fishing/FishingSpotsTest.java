package com.alfgoto.rune.gameplay.fishing;

import static com.alfgoto.rune.gameplay.fishing.FakeSpotWorld.SEA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.content.places.CorePlaces;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.places.PlaceRegistry;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerFishEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.FishHookMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

class FishingSpotsTest {

    /** 60 s lifetime, 10 s gap, 180 s rest, 5 s unseen: fixed so the clock is easy to follow. */
    private static final SpotSettings SETTINGS = new SpotSettings(1, 32, 4, 20, 8, 16, 16, 60, 60, 10, 180, 5);

    private ServerMock server;
    private WorldMock world;
    private PlayerMock player;
    private final FakeSpotWorld water = new FakeSpotWorld();
    private final List<String> effects = new ArrayList<>();
    private long now = 1000;
    private FishingSpots spots;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("sea");
        player = join(0, 0);
        PlaceRegistry places = new PlaceRegistry();
        CorePlaces.registerAll(places);
        spots = new FishingSpots(
                places, SETTINGS, w -> water, server::getOnlinePlayers, () -> now, new Random(1));
        server.getPluginManager()
                .registerEvents(
                        new Listener() {
                            @EventHandler
                            public void onEffect(EffectUsedEvent event) {
                                effects.add(event.effectId());
                            }
                        },
                        MockBukkit.createMockPlugin());
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private PlayerMock join(double x, double z) {
        PlayerMock joined = server.addPlayer();
        joined.teleport(new Location(world, x, SEA + 1, z));
        return joined;
    }

    private void sea() {
        water.pool(-30, 30, -30, 30, 2);
    }

    /** Beats every online player once per 10 ticks, as the Heartbeat does. */
    private void run(int seconds) {
        for (int i = 0; i < seconds * 2; i++) {
            now += 10;
            server.getOnlinePlayers().forEach(p -> spots.beat(p));
        }
    }

    private FishingSpot only() {
        assertEquals(1, spots.living().size());
        return spots.living().get(0);
    }

    @Test
    void aSpotAppearsNearAPlayerByTheSea() {
        sea();
        run(1);
        FishingSpot spot = only();
        assertEquals(SpotFamily.OCEAN, spot.family());
        assertTrue(spot.center().distance(player.getLocation()) <= 32);
        assertTrue(effects.contains("fishing_spot_new"));
        assertTrue(effects.contains("fishing_spot_ocean"));
    }

    @Test
    void noSpotWithoutWater() {
        run(10);
        assertTrue(spots.living().isEmpty());
    }

    @Test
    void noSpotInAnotherBiomeAndCaveSpotsInCaves() {
        sea();
        water.biome = "minecraft:river";
        run(10);
        assertTrue(spots.living().isEmpty());
        water.biome = "minecraft:lush_caves";
        run(1);
        assertEquals(SpotFamily.CAVE, only().family());
        assertTrue(effects.contains("fishing_spot_cave"));
    }

    @Test
    void unloadedChunksAreNeverRead() {
        sea();
        water.loadedMaxX = 0;
        run(30);
        assertTrue(spots.living().stream().allMatch(spot -> spot.x() < 0));
    }

    @Test
    void itDisappearsAndAnotherOneAppearsElsewhere() {
        sea();
        run(1);
        FishingSpot first = only();
        run(61);
        assertTrue(spots.living().isEmpty(), "waits before the next one");
        run(10);
        FishingSpot second = only();
        assertFalse(first.overlaps(world, second.x(), second.y(), second.z()));
    }

    @Test
    void aSmallPoolCannotHoldAPermanentSpot() {
        water.pool(4, 6, -1, 1, 2);
        run(60);
        only();
        run(62);
        assertTrue(spots.living().isEmpty());
        run(110);
        assertTrue(spots.living().isEmpty(), "no spot where the last one just was");
        run(60);
        assertFalse(spots.living().isEmpty(), "it may come back later");
    }

    @Test
    void twoPlayersShareOneSpot() {
        sea();
        PlayerMock friend = join(3, 3);
        run(5);
        FishingSpot spot = only();
        assertEquals(spot, spots.at(spot.center()).orElseThrow());
        for (PlayerMock angler : List.of(player, friend)) {
            assertFalse(bite(angler, spot.center(), PlayerFishEvent.State.BITE).isCancelled());
        }
    }

    @Test
    void aSpotNobodyIsNearIsRemoved() {
        sea();
        run(1);
        player.teleport(new Location(world, 500, SEA + 1, 500));
        run(6);
        assertTrue(spots.living().isEmpty());
    }

    @Test
    void aDrainedSpotIsRemoved() {
        sea();
        run(1);
        water.drain();
        run(1);
        assertTrue(spots.living().isEmpty());
    }

    @Test
    void durationBonusMakesSpotsStayLonger() {
        sea();
        spots.addDurationBonus(p -> 1.0);
        run(1);
        run(90);
        only();
        assertEquals(2.0, spots.durationFactor(player));
    }

    @Test
    void frequencyBonusShortensTheWait() {
        sea();
        spots.addFrequencyBonus(p -> 1.0);
        run(1);
        only();
        // A spot every (60 + 10) / 2 = 35 s, so the second one is there before the first is gone.
        run(33);
        only();
        run(3);
        assertEquals(2, spots.living().size());
        assertEquals(2.0, spots.frequencyFactor(player));
    }

    @Test
    void moreFrequencyMeansMoreSpots() {
        sea();
        double[] bonus = {0};
        spots.addFrequencyBonus(p -> bonus[0]);
        int none = spotsSeen(700);
        bonus[0] = 0.4;
        int some = spotsSeen(700);
        bonus[0] = 1.0;
        int most = spotsSeen(700);
        assertTrue(none < some && some < most, none + " " + some + " " + most);
        assertTrue(most >= 2 * none - 2, none + " " + most);
    }

    @Test
    void theBestFrequencyOfTheNearbyPlayersWinsAndDoesNotAddUp() {
        sea();
        PlayerMock friend = join(3, 3);
        spots.addFrequencyBonus(p -> p.equals(friend) ? 1.0 : 0);
        run(1);
        run(36);
        assertEquals(2, spots.living().size(), "the friend's Rune helps");
        spots.addFrequencyBonus(p -> p.equals(player) ? 1.0 : 0);
        run(10);
        assertEquals(2, spots.living().size(), "two Runes are no better than one");
    }

    @Test
    void theBestDurationOfTheNearbyPlayersWinsAndDoesNotAddUp() {
        sea();
        PlayerMock friend = join(3, 3);
        spots.addDurationBonus(p -> p.equals(friend) ? 1.0 : 0);
        spots.addDurationBonus(p -> p.equals(player) ? 0.4 : 0);
        run(1);
        FishingSpot spot = only();
        assertEquals(120 * 20, spot.endsAt() - spot.bornAt());
    }

    /** How many different spots are alive at some point in the next {@code seconds}. */
    private int spotsSeen(int seconds) {
        Set<FishingSpot> seen = new HashSet<>();
        for (int i = 0; i < seconds; i++) {
            run(1);
            seen.addAll(spots.living());
        }
        return seen.size();
    }

    @Test
    void createMakesASpotFollowingTheRules() {
        water.pool(4, 6, -1, 1, 2);
        // The player looks at the bottom corner of the pool.
        FishingSpot spot = spots.create(player, new Location(world, 4, SEA - 1, -1)).orElseThrow();
        assertEquals(new Location(world, 5.5, SEA + 0.9, 0.5), spot.center());
        assertTrue(spots.create(player, spot.center()).isEmpty(), "no two spots on the same water");
        water.biome = "minecraft:plains";
        assertTrue(spots.create(player, new Location(world, 15, SEA, 0)).isEmpty());
    }

    @Test
    void nothingBitesOutsideASpot() {
        sea();
        Location bobber = new Location(world, 0.5, SEA + 0.8, 0.5);
        assertTrue(bite(player, bobber, PlayerFishEvent.State.LURED).isCancelled());
        assertTrue(bite(player, bobber, PlayerFishEvent.State.BITE).isCancelled());
        assertFalse(bite(player, bobber, PlayerFishEvent.State.FISHING).isCancelled());
    }

    @Test
    void insideASpotItBitesButNotBesideIt() {
        sea();
        run(1);
        FishingSpot spot = only();
        assertFalse(bite(player, spot.center(), PlayerFishEvent.State.LURED).isCancelled());
        assertFalse(bite(player, spot.center().add(1, 0, -1), PlayerFishEvent.State.BITE).isCancelled());
        assertTrue(bite(player, spot.center().add(2, 0, 0), PlayerFishEvent.State.BITE).isCancelled());
    }

    @Test
    void aStartedBiteCanStillBeCaughtWhenTheSpotIsGone() {
        sea();
        run(1);
        Location bobber = only().center();
        run(61);
        assertFalse(bite(player, bobber, PlayerFishEvent.State.CAUGHT_FISH).isCancelled());
        assertTrue(bite(player, bobber, PlayerFishEvent.State.BITE).isCancelled());
    }

    private PlayerFishEvent bite(PlayerMock angler, Location bobber, PlayerFishEvent.State state) {
        FishHookMock hook = new FishHookMock(server, UUID.randomUUID());
        hook.setLocation(bobber);
        PlayerFishEvent event = new PlayerFishEvent(angler, null, hook, state);
        new FishingBiteListener(spots).onFish(event);
        return event;
    }
}
