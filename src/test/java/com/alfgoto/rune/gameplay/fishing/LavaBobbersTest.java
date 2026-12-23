package com.alfgoto.rune.gameplay.fishing;

import static com.alfgoto.rune.gameplay.fishing.FakeSpotWorld.SEA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.content.places.CorePlaces;
import com.alfgoto.rune.gameplay.places.PlaceRegistry;
import com.alfgoto.rune.gameplay.rewards.Drop;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.FishHookMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Bobbers in lava (docs/jobs/fishing/lava-fishing.md). */
class LavaBobbersTest {

    private static final SpotSettings SPOTS = new SpotSettings(1, 32, 4, 20, 8, 16, 16, 600, 600, 10, 180, 5, 3, 6, 1);

    private static final LavaSettings LAVA = new LavaSettings(1.12, 0.08, 20, 20, 30, 1, 6);

    private final List<PlayerFishEvent> events = new ArrayList<>();
    private final List<Runnable> later = new ArrayList<>();
    private boolean hasEffect = true;
    private int rodWear;

    private ServerMock server;
    private WorldMock world;
    private PlayerMock player;
    private FishingSpots spots;
    private LavaBobbers bobbers;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("nether");
        player = server.addPlayer();
        player.teleport(new Location(world, 0, SEA + 1, 0));
        player.getInventory().setItemInMainHand(new ItemStack(Material.FISHING_ROD));
        FakeSpotWorld lava = new FakeSpotWorld();
        lava.filledWith = Material.LAVA;
        lava.biome = "minecraft:nether_wastes";
        lava.pool(-30, 30, -30, 30, 2);
        PlaceRegistry places = new PlaceRegistry();
        CorePlaces.registerAll(places);
        spots = new FishingSpots(places, SPOTS, w -> lava, server::getOnlinePlayers, () -> 1000, new Random(1));
        spots.beat(player);
        BiteSpeed bites = new BiteSpeed();
        bites.add(bobber -> spots.isGolden(bobber) ? 2 : 1);
        bobbers = new LavaBobbers(
                LAVA,
                p -> hasEffect,
                (ticks, task) -> later.add(task),
                (p, hand) -> rodWear++,
                bites::speed,
                new Random(1));
        var plugin = MockBukkit.createMockPlugin();
        server.getPluginManager().registerEvents(new FishingBiteListener(spots), plugin);
        server.getPluginManager().registerEvents(bobbers, plugin);
        server.getPluginManager()
                .registerEvents(
                        new Listener() {
                            @EventHandler
                            public void onFish(PlayerFishEvent event) {
                                events.add(event);
                            }
                        },
                        plugin);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private FishingSpot spot() {
        return spots.living().get(0);
    }

    /** A cast whose bobber is in the lava at {@code x, z}. */
    private FishHookMock cast(double x, double z) {
        Location at = new Location(world, x, SEA + 0.5, z);
        at.getBlock().setType(Material.LAVA);
        FishHookMock hook = new FishHookMock(server, UUID.randomUUID());
        server.registerEntity(hook);
        hook.setLocation(at);
        hook.setMinWaitTime(1);
        hook.setMaxWaitTime(1);
        hook.setMinLureTime(1);
        hook.setMaxLureTime(1);
        call(hook, PlayerFishEvent.State.FISHING);
        return hook;
    }

    private FishHookMock castInSpot() {
        Location center = spot().center();
        return cast(center.getX(), center.getZ());
    }

    private void call(FishHookMock hook, PlayerFishEvent.State state) {
        server.getPluginManager().callEvent(new PlayerFishEvent(player, null, hook, EquipmentSlot.HAND, state));
    }

    private void beat(int ticks) {
        for (int i = 0; i < ticks; i++) {
            bobbers.beat(player);
        }
    }

    private List<ItemDisplay> floats() {
        return List.copyOf(world.getEntitiesByClass(ItemDisplay.class)).stream()
                .filter(display -> !display.isDead())
                .toList();
    }

    private Item caught() {
        return (Item) events.stream()
                .filter(event -> event.getState() == PlayerFishEvent.State.CAUGHT_FISH)
                .findFirst()
                .orElseThrow()
                .getCaught();
    }

    private void quit() {
        server.getPluginManager()
                .callEvent(new PlayerQuitEvent(
                        player, Component.empty(), PlayerQuitEvent.QuitReason.DISCONNECTED));
    }

    private long count(PlayerFishEvent.State state) {
        return events.stream().filter(event -> event.getState() == state).count();
    }

    @Test
    void aNetherSpotIsInLava() {
        assertEquals(SpotFamily.NETHER, spot().family());
    }

    @Test
    void withTheEffectTheBobberFloatsAndBites() {
        FishHookMock hook = castInSpot();
        beat(1);
        assertEquals(1, floats().size());
        assertEquals(List.of(hook), floats().get(0).getPassengers());
        beat(10);
        assertEquals(1, count(PlayerFishEvent.State.BITE));
        assertTrue(hook.isValid());
    }

    @Test
    void theBobberStaysOutOfTheLavaAlsoWhenItDips() {
        castInSpot();
        beat(1);
        // The lava block is at SEA, so its top is SEA + 1.
        double lowest = SEA + 1 + LavaBobbers.RIDING_DROP;
        assertTrue(floats().get(0).getLocation().getY() >= lowest);
        beat(5);
        assertEquals(1, count(PlayerFishEvent.State.BITE));
        assertTrue(floats().get(0).getLocation().getY() >= lowest);
    }

    @Test
    void withoutTheEffectTheBobberBurns() {
        hasEffect = false;
        FishHookMock hook = castInSpot();
        beat(10);
        assertFalse(hook.isValid());
        assertTrue(floats().isEmpty());
        assertEquals(0, count(PlayerFishEvent.State.BITE));
    }

    @Test
    void losingTheEffectBurnsAFloatingBobber() {
        FishHookMock hook = castInSpot();
        beat(1);
        hasEffect = false;
        beat(1);
        assertFalse(hook.isValid());
        assertTrue(floats().isEmpty());
    }

    @Test
    void nothingBitesOutsideASpot() {
        cast(spot().center().getX() + 100, spot().center().getZ());
        beat(100);
        assertEquals(0, count(PlayerFishEvent.State.BITE));
    }

    @Test
    void aMissedBiteWaitsForTheNextOne() {
        castInSpot();
        beat(100);
        assertTrue(count(PlayerFishEvent.State.FAILED_ATTEMPT) >= 2);
        assertTrue(count(PlayerFishEvent.State.BITE) >= 3);
    }

    /** A cast in the spot with a long wait (40 ticks) and swim (20 ticks), already floating. */
    private void castSlowInSpot() {
        FishHookMock hook = castInSpot();
        hook.setMaxWaitTime(40);
        hook.setMinWaitTime(40);
        hook.setMaxLureTime(20);
        hook.setMinLureTime(20);
        beat(1);
    }

    private void turnGold() {
        assertTrue(spots.makeGolden(player, spot().center(), 60));
    }

    @Test
    void inAGoldenSpotTheWaitAndTheSwimGoTwiceAsFast() {
        turnGold();
        castSlowInSpot();
        beat(29);
        assertEquals(0, count(PlayerFishEvent.State.BITE));
        beat(1);
        assertEquals(1, count(PlayerFishEvent.State.BITE));
    }

    @Test
    void aLineAlreadyWaitingSpeedsUpWhenTheSpotTurnsGold() {
        castSlowInSpot();
        // 20 of the 40 ticks of wait at the normal speed, then 10 + 10 in gold.
        beat(20);
        turnGold();
        beat(19);
        assertEquals(0, count(PlayerFishEvent.State.BITE));
        beat(1);
        assertEquals(1, count(PlayerFishEvent.State.BITE));
    }

    @Test
    void aGoldenSpotDoesNotShortenTheCatchWindow() {
        turnGold();
        castSlowInSpot();
        beat(30);
        beat(LAVA.biteMinTicks() - 1);
        assertEquals(0, count(PlayerFishEvent.State.FAILED_ATTEMPT));
        beat(1);
        assertEquals(1, count(PlayerFishEvent.State.FAILED_ATTEMPT));
    }

    @Test
    void reelingOnABiteGivesACatchThatCannotBurn() {
        FishHookMock hook = castInSpot();
        beat(5);
        assertEquals(1, count(PlayerFishEvent.State.BITE));
        call(hook, PlayerFishEvent.State.REEL_IN);

        assertEquals(1, count(PlayerFishEvent.State.CAUGHT_FISH));
        Item item = caught();
        assertTrue(item.isInvulnerable());
        assertEquals(1, rodWear);
        assertTrue(floats().isEmpty());
        // Still on the way after a while (it hit something): it is brought to the player.
        later.forEach(Runnable::run);
        assertEquals(player.getLocation(), item.getLocation());
    }

    private static Drop drop() {
        return new Drop() {
            @Override
            public Component describe() {
                return Component.empty();
            }

            @Override
            public void give(Player target) {}
        };
    }

    @Test
    void anExtraCatchCannotBurnEither() {
        List<Item> extras = new ArrayList<>();
        server.getPluginManager()
                .registerEvents(
                        new Listener() {
                            @EventHandler
                            public void onCatch(PlayerFishEvent event) {
                                if (event.getState() == PlayerFishEvent.State.CAUGHT_FISH) {
                                    Item item = world.dropItem(
                                            event.getHook().getLocation(), new ItemStack(Material.COD));
                                    extras.add(item);
                                    new FishingCatchEvent(
                                                    player,
                                                    drop(),
                                                    event.getHook().getLocation(),
                                                    new FishingCatchEvent.Extra(event, item))
                                            .callEvent();
                                }
                            }
                        },
                        MockBukkit.createMockPlugin());
        FishHookMock hook = castInSpot();
        beat(5);
        call(hook, PlayerFishEvent.State.REEL_IN);

        Item extra = extras.getFirst();
        assertTrue(extra.isInvulnerable());
        later.forEach(Runnable::run);
        assertEquals(player.getLocation(), extra.getLocation());
    }

    @Test
    void leavingBeforeTheCatchArrivesRemovesIt() {
        FishHookMock hook = castInSpot();
        beat(5);
        call(hook, PlayerFishEvent.State.REEL_IN);
        quit();
        assertTrue(caught().isDead());
    }

    @Test
    void dyingBeforeTheCatchArrivesRemovesIt() {
        FishHookMock hook = castInSpot();
        beat(5);
        call(hook, PlayerFishEvent.State.REEL_IN);
        player.setHealth(0);
        assertTrue(caught().isDead());
    }

    @Test
    void aCatchThatArrivedStaysWhenThePlayerLeaves() {
        FishHookMock hook = castInSpot();
        beat(5);
        call(hook, PlayerFishEvent.State.REEL_IN);
        later.forEach(Runnable::run);
        quit();
        assertFalse(caught().isDead());
    }

    @Test
    void reelingWithoutABiteGivesNothing() {
        FishHookMock hook = castInSpot();
        beat(1);
        call(hook, PlayerFishEvent.State.REEL_IN);
        assertEquals(0, count(PlayerFishEvent.State.CAUGHT_FISH));
        assertTrue(floats().isEmpty());
    }

    @Test
    void switchingSlotRemovesTheBobber() {
        FishHookMock hook = castInSpot();
        beat(1);
        player.getInventory().setHeldItemSlot(1);
        beat(1);
        assertFalse(hook.isValid());
        assertTrue(floats().isEmpty());
    }

    @Test
    void leavingRemovesTheBobber() {
        FishHookMock hook = castInSpot();
        beat(1);
        quit();
        assertFalse(hook.isValid());
        assertTrue(floats().isEmpty());
    }

    @Test
    void dyingRemovesTheBobber() {
        FishHookMock hook = castInSpot();
        beat(1);
        player.setHealth(0);
        beat(1);
        assertFalse(hook.isValid());
        assertTrue(floats().isEmpty());
    }

    @Test
    void theFloatGoesWithABobberVanillaDropped() {
        FishHookMock hook = castInSpot();
        beat(1);
        hook.remove();
        beat(1);
        assertTrue(floats().isEmpty());
    }
}
