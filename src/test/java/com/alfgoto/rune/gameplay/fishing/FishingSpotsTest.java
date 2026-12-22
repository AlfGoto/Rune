package com.alfgoto.rune.gameplay.fishing;

import static com.alfgoto.rune.gameplay.fishing.FakeSpotWorld.SEA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.content.places.CorePlaces;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.places.PlaceRegistry;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.inventory.ItemStack;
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
    private static final SpotSettings SETTINGS = new SpotSettings(1, 32, 4, 20, 8, 16, 16, 60, 60, 10, 180, 5, 3, 6, 1);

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
        joined.getInventory().setItemInMainHand(rod());
        return joined;
    }

    private static ItemStack rod() {
        return new ItemStack(Material.FISHING_ROD);
    }

    private static void putAway(PlayerMock angler) {
        angler.getInventory().setItemInMainHand(null);
        angler.getInventory().setItemInOffHand(null);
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
    void noRodMeansNoSpotAndNoWaterSearch() {
        sea();
        putAway(player);
        run(10);
        assertTrue(spots.living().isEmpty());
        assertEquals(0, water.blockReads);
    }

    @Test
    void aRodInTheOffHandCountsToo() {
        sea();
        putAway(player);
        player.getInventory().setItemInOffHand(rod());
        run(1);
        only();
    }

    @Test
    void puttingTheRodAwayKeepsTheSpotsAndStartsNoNewOne() {
        sea();
        useShippedNumbers();
        run(1);
        FishingSpot spot = only();
        long endsAt = spot.endsAt();
        putAway(player);
        run(60);
        assertEquals(spot, only());
        assertEquals(endsAt, spot.endsAt());
        run(200);
        assertTrue(spots.living().isEmpty());
        player.getInventory().setItemInMainHand(rod());
        run(1);
        only();
    }

    @Test
    void aPlayerWithoutARodKeepsAFriendsSpotAlive() {
        sea();
        PlayerMock friend = join(3, 3);
        putAway(friend);
        run(1);
        FishingSpot spot = only();
        player.teleport(new Location(world, 500, SEA + 1, 500));
        putAway(player);
        run(20);
        assertEquals(spot, only());
    }

    @Test
    void aRiverHasSpots() {
        aSmallSurfaceWaterHasASpot("minecraft:river");
    }

    @Test
    void aPlainsLakeHasSpots() {
        aSmallSurfaceWaterHasASpot("minecraft:plains");
    }

    private void aSmallSurfaceWaterHasASpot(String biome) {
        water.biome = biome;
        water.pool(4, 6, -1, 1, 2);
        run(1);
        assertEquals(SpotFamily.OCEAN, only().family());
    }

    @Test
    void undergroundWaterOnlyHasSpotsInCaves() {
        sea();
        water.biome = "minecraft:plains";
        water.underground = true;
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
    void inOpenOceanAPlayerKeepsThreeSpots() {
        sea();
        useShippedNumbers();
        run(1);
        assertEquals(1, spots.living().size(), "the first one at once, not all of them");
        run(12);
        assertEquals(3, spots.living().size());
        keeps(3, 600);
    }

    @Test
    void withFrequentSpotsFiveAPlayerKeepsThirteenSpots() {
        sea();
        useShippedNumbers();
        spots.addExtraSpots(p -> 10);
        run(1);
        assertEquals(1, spots.living().size());
        run(19);
        assertEquals(13, spots.living().size());
        keeps(13, 600);
    }

    @Test
    void oneSpotEndingDoesNotBlockTheFreePlaces() {
        sea();
        useShippedNumbers();
        run(1);
        FishingSpot first = only();
        water.cover(first.x(), first.z());
        run(1);
        assertTrue(spots.living().isEmpty(), "nothing appears as one ends");
        run(8);
        assertEquals(2, spots.living().size(), "the free places fill, the ended one waits");
        run(10);
        assertEquals(3, spots.living().size());
    }

    @Test
    void threeSpotsNeverStartOrEndTogether() {
        sea();
        useShippedNumbers();
        neverTogether(3 * 20);
    }

    @Test
    void thirteenSpotsNeverStartOrEndTogether() {
        sea();
        useShippedNumbers();
        spots.addExtraSpots(p -> 10);
        neverTogether(20);
    }

    @Test
    void twoPlayersDoNotMakeSpotsStartTogether() {
        sea();
        useShippedNumbers();
        join(20, 0);
        neverTogether(3 * 20);
    }

    /** Twenty minutes beat by beat: any two starts or ends are at least {@code gap} ticks apart. */
    private void neverTogether(long gap) {
        List<FishingSpot> before = List.of();
        long last = now - gap;
        long starts = 0;
        long ends = 0;
        for (int beat = 0; beat < 2400; beat++) {
            now += 10;
            server.getOnlinePlayers().forEach(p -> spots.beat(p));
            List<FishingSpot> living = spots.living();
            List<FishingSpot> old = before;
            long born = living.stream().filter(spot -> !old.contains(spot)).count();
            long gone = old.stream().filter(spot -> !living.contains(spot)).count();
            if (born + gone > 0) {
                assertEquals(1, born + gone, "together at tick " + now);
                assertTrue(now - last >= gap, "only " + (now - last) + " ticks apart at tick " + now);
                last = now;
                starts += born;
                ends += gone;
            }
            before = living;
        }
        assertTrue(starts > 10 && ends > 10, starts + " starts, " + ends + " ends");
    }

    @Test
    void theMostExtraSpotsOfTheNearbyPlayersWinsAndDoesNotAddUp() {
        sea();
        PlayerMock friend = join(3, 3);
        spots.addExtraSpots(p -> p.equals(friend) ? 2 : 0);
        run(10);
        assertEquals(3, spots.living().size(), "the friend's Rune helps");
        spots.addExtraSpots(p -> p.equals(player) ? 2 : 0);
        run(5);
        assertEquals(3, spots.living().size(), "two Runes are no better than one");
    }

    @Test
    void theBestDurationOfTheNearbyPlayersWinsAndDoesNotAddUp() {
        sea();
        PlayerMock friend = join(3, 3);
        spots.addDurationBonus(p -> p.equals(friend) ? 1.0 : 0);
        spots.addDurationBonus(p -> p.equals(player) ? 0.4 : 0);
        long born = now + 10;
        run(1);
        assertEquals(born + 120 * 20, only().endsAt());
    }

    /** The numbers of {@code config/fishing.yml}, instead of the fixed ones of {@link #SETTINGS}. */
    private void useShippedNumbers() {
        YamlConfiguration config = YamlConfiguration.loadConfiguration(
                new InputStreamReader(getClass().getResourceAsStream("/config.yml"), StandardCharsets.UTF_8));
        PlaceRegistry places = new PlaceRegistry();
        CorePlaces.registerAll(places);
        spots = new FishingSpots(
                places, SpotSettings.load(config), w -> water, server::getOnlinePlayers, () -> now, new Random(1));
    }

    /**
     * Every second: never more than {@code wanted} spots, no two on the same water, and a place is only empty for a
     * short while after its spot disappeared (the 10 s gap, plus the wait for a quiet moment).
     */
    private void keeps(int wanted, int seconds) {
        Map<FishingSpot, Integer> lastSeen = new HashMap<>();
        for (int second = 0; second < seconds; second++) {
            run(1);
            List<FishingSpot> living = spots.living();
            for (FishingSpot spot : living) {
                lastSeen.put(spot, second);
                assertEquals(
                        1,
                        living.stream()
                                .filter(other -> other.overlaps(world, spot.x(), spot.y(), spot.z()))
                                .count());
            }
            int at = second;
            long justEnded = lastSeen.values().stream().filter(seen -> seen < at && at - seen <= 18).count();
            assertTrue(living.size() <= wanted, "too many: " + living.size());
            assertTrue(living.size() + justEnded >= wanted, "lost spots at " + at + " s: " + living.size());
        }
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
