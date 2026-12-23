package com.alfgoto.rune.gameplay.fishing;

import static com.alfgoto.rune.gameplay.fishing.FakeSpotWorld.SEA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.content.places.CorePlaces;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.gameplay.places.PlaceRegistry;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** The Trident in Fishing Spots (docs/jobs/fishing/trident-fishing.md). */
class TridentFishingTest {

    private static final SpotSettings SETTINGS = new SpotSettings(1, 32, 4, 20, 8, 16, 16, 60, 60, 10, 180, 5, 3, 6, 1);

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private WorldMock world;
    private ItemRegistry items;
    private FishingLoot loot;
    private FishingSpots spots;
    private TridentFishing fishing;
    private final FakeSpotWorld water = new FakeSpotWorld();
    private final List<FishingCatchEvent> catches = new ArrayList<>();
    private final List<JobActionEvent> actions = new ArrayList<>();
    private long now = 1000;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        // MockBukkit SKIPS a test on what it lacks: the player joins before the plugin loads (no getVirtualHost for
        // the pack join listener), in a world that has populators (Custom ores).
        world = new WorldMock() {
            private final List<BlockPopulator> populators = new ArrayList<>();

            @Override
            public List<BlockPopulator> getPopulators() {
                return populators;
            }
        };
        server.addWorld(world);
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        player.teleport(new Location(world, 0, SEA + 1, 0));
        items = plugin.context().get(ItemRegistry.class);
        loot = plugin.context().get(FishingLoot.class);
        PlaceRegistry places = new PlaceRegistry();
        CorePlaces.registerAll(places);
        spots = new FishingSpots(
                places, SETTINGS, w -> water, server::getOnlinePlayers, () -> now, new Random(1));
        spots.addSpotItem(TridentFishingModule.runeTrident(items));
        fishing = new TridentFishing(spots, loot, plugin.context().get(CatchXpListener.class), new Random(3));
        server.getPluginManager()
                .registerEvents(
                        new Listener() {
                            @EventHandler
                            public void onCatch(FishingCatchEvent event) {
                                catches.add(event);
                            }

                            @EventHandler
                            public void onAction(JobActionEvent event) {
                                actions.add(event);
                            }
                        },
                        MockBukkit.createMockPlugin());
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private ItemStack runeTrident() {
        return items.create(items.get("trident"), 1);
    }

    private void beat() {
        now += 10;
        spots.beat(player);
    }

    /** A spot of the pool around the player, with a Trident in the hand to make it appear. */
    private FishingSpot spot() {
        water.pool(-30, 30, -30, 30, 2);
        player.getInventory().setItemInMainHand(runeTrident());
        beat();
        player.getInventory().setItemInMainHand(null);
        return spots.living().getFirst();
    }

    /** One tick of a trident falling straight through the middle of the spot. */
    private boolean throwInto(FishingSpot spot) {
        Location center = spot.center();
        return fishing.moved(player, null, center.clone().add(0, 2, 0), center.clone().add(0, -1, 0));
    }

    private long stacksInInventory() {
        return Arrays.stream(player.getInventory().getContents())
                .filter(Objects::nonNull)
                .count();
    }

    @Test
    void aTridentInEitherHandMakesSpotsAppear() {
        water.pool(-30, 30, -30, 30, 2);
        player.getInventory().setItemInOffHand(runeTrident());
        beat();
        assertEquals(1, spots.living().size());

        spots.end(spots.living().getFirst());
        player.getInventory().setItemInOffHand(null);
        player.getInventory().setItemInMainHand(runeTrident());
        now += 400;
        beat();
        assertEquals(1, spots.living().size());
    }

    @Test
    void aVanillaTridentMakesNoSpot() {
        water.pool(-30, 30, -30, 30, 2);
        player.getInventory().setItemInMainHand(new ItemStack(Material.TRIDENT));
        beat();
        assertTrue(spots.living().isEmpty());
    }

    @Test
    void oneThrowGivesOneCatchAndEndsTheSpot() {
        FishingSpot spot = spot();
        assertTrue(throwInto(spot));
        assertTrue(spots.at(spot.center()).isEmpty());
        assertTrue(spots.living().isEmpty());
        assertEquals(1, catches.size());
        assertEquals(1, stacksInInventory());
        assertEquals(1, actions.size());
        assertEquals("ocean", actions.getFirst().caught().family());
        assertTrue(actions.getFirst().xp() > 0);
    }

    @Test
    void theCatchHasBasicOdds() {
        AtomicInteger asked = new AtomicInteger();
        loot.addLuckBonus(p -> asked.incrementAndGet());
        loot.addSpotLuckBonus(at -> asked.incrementAndGet());
        loot.addFamilyLuckBonus(SpotFamily.OCEAN, p -> asked.incrementAndGet());
        loot.addSpotKindFactor((at, kind) -> asked.incrementAndGet());
        assertTrue(throwInto(spot()));
        assertEquals(1, catches.size());
        assertEquals(0, asked.get());
    }

    @Test
    void twoTridentsInTheSameSpotGiveOneCatch() {
        FishingSpot spot = spot();
        assertTrue(throwInto(spot));
        assertFalse(throwInto(spot));
        assertFalse(spots.end(spot));
        assertEquals(1, catches.size());
    }

    @Test
    void aFastTridentCrossingTheWholeSpotStillCatches() {
        Location center = spot().center();
        assertTrue(fishing.moved(player, null, center.clone().add(-3, 1, 0), center.clone().add(3, -1.5, 0)));
    }

    @Test
    void flyingJustAboveTheWaterDoesNotCount() {
        Location center = spot().center();
        assertFalse(fishing.moved(player, null, center.clone().add(-3, 0.4, 0), center.clone().add(3, 0.4, 0)));
        assertEquals(1, spots.living().size());
        assertTrue(catches.isEmpty());
    }

    @Test
    void aGoldenSpotIsLeftAlone() {
        FishingSpot spot = spot();
        assertTrue(spots.makeGolden(player, spot.center(), 30));
        assertFalse(throwInto(spot));
        assertTrue(spots.isGolden(spot.center()));
        assertTrue(catches.isEmpty());
    }

    @Test
    void aLavaSpotIsLeftAlone() {
        water.filledWith = Material.LAVA;
        water.biome = "minecraft:nether_wastes";
        water.overworld = false;
        FishingSpot spot = spot();
        assertEquals(SpotFamily.NETHER, spot.family());
        assertFalse(throwInto(spot));
        assertEquals(1, spots.living().size());
        assertTrue(catches.isEmpty());
    }
}
