package com.alfgoto.rune.gameplay.fishing;

import static com.alfgoto.rune.gameplay.fishing.FakeSpotWorld.SEA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.content.places.CorePlaces;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.places.PlaceRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Golden Spots (docs/jobs/fishing/leviathan.md). */
class GoldenSpotTest {

    /** One spot that lives 20 s, so that 60 s of gold clearly outlasts it. */
    private static final SpotSettings SETTINGS = new SpotSettings(1, 32, 4, 20, 8, 16, 16, 20, 20, 10, 180, 5, 3, 6, 1);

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
        player = server.addPlayer();
        player.teleport(new Location(world, 0, SEA + 1, 0));
        player.getInventory().setItemInMainHand(new ItemStack(Material.FISHING_ROD));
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
        water.pool(-30, 30, -30, 30, 2);
        run(1);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private void run(int seconds) {
        for (int i = 0; i < seconds * 2; i++) {
            now += 10;
            server.getOnlinePlayers().forEach(p -> spots.beat(p));
        }
    }

    private FishingSpot first() {
        return spots.living().get(0);
    }

    /** A bobber in the middle of the spot. */
    private static Location in(FishingSpot spot) {
        return spot.center();
    }

    @Test
    void aGoldenSpotLastsSixtySecondsEvenWhenItWasAboutToDisappear() {
        FishingSpot spot = first();
        Location bobber = in(spot);
        run(15);
        assertTrue(spots.makeGolden(player, bobber, 60));
        assertTrue(effects.contains("golden_spot_new"));

        effects.clear();
        run(59);
        assertSame(spot, spots.at(bobber).orElseThrow());
        assertTrue(spots.isGolden(bobber));
        assertTrue(effects.contains("golden_spot"));

        run(2);
        assertFalse(spots.isGolden(bobber));
    }

    @Test
    void aLongLivingSpotGoesBackToNormalAfterTheGold() {
        FishingSpot spot = first();
        Location bobber = in(spot);
        // 5 s of gold on a spot with about 20 s left: it keeps its own end.
        long end = spot.endsAt();
        assertTrue(spots.makeGolden(player, bobber, 5));
        effects.clear();
        run(6);
        assertEquals(end, spot.endsAt());
        assertSame(spot, spots.at(bobber).orElseThrow());
        assertFalse(spots.isGolden(bobber));
        assertTrue(effects.contains("fishing_spot_ocean"));
    }

    @Test
    void aGoldenSpotCannotBeRestarted() {
        Location bobber = in(first());
        assertTrue(spots.makeGolden(player, bobber, 60));
        run(30);
        assertFalse(spots.makeGolden(player, bobber, 60));
        run(31);
        assertFalse(spots.isGolden(bobber));
    }

    @Test
    void noGoldOutsideASpot() {
        Location dry = new Location(world, 500, SEA, 500);
        assertFalse(spots.makeGolden(player, dry, 60));
        assertFalse(spots.isGolden(dry));
    }

    @Test
    void itStaysEvenWhenEveryoneLeaves() {
        Location bobber = in(first());
        assertTrue(spots.makeGolden(player, bobber, 60));
        player.teleport(new Location(world, 500, SEA + 1, 500));
        run(30);
        assertTrue(spots.isGolden(bobber));
    }

    @Test
    void everyPlayerInItGetsTheLuck() {
        FishingLoot loot = new FishingLoot(null, new java.util.EnumMap<>(FishingLoot.Kind.class));
        loot.addSpotLuckBonus(bobber -> spots.isGolden(bobber) ? 1 : 0);
        PlayerMock other = server.addPlayer();
        Location bobber = in(first());
        assertEquals(0, loot.luck(other, bobber));

        spots.makeGolden(player, bobber, 60);

        assertEquals(1, loot.luck(player, bobber));
        assertEquals(1, loot.luck(other, bobber));
        assertEquals(0, loot.luck(other, new Location(world, 500, SEA, 500)));
    }
}
