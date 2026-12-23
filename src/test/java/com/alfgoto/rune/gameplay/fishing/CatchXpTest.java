package com.alfgoto.rune.gameplay.fishing;

import static com.alfgoto.rune.gameplay.fishing.FakeSpotWorld.SEA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.content.places.CorePlaces;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.jobs.LevelCurve;
import com.alfgoto.rune.gameplay.places.PlaceRegistry;
import com.alfgoto.rune.storage.PlayerStorage;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerFishEvent;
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

class CatchXpTest {

    private static final SpotSettings SPOTS = new SpotSettings(1, 32, 4, 20, 8, 16, 16, 60, 60, 10, 180, 5, 3, 6, 1);

    private static final CatchSettings CATCHES = new CatchSettings(
            2,
            Map.of(
                    Rarity.COMMON, 8.0,
                    Rarity.UNCOMMON, 14.0,
                    Rarity.RARE, 24.0,
                    Rarity.EPIC, 40.0,
                    Rarity.LEGENDARY, 70.0),
            Set.of(Material.STICK, Material.FISHING_ROD),
            Set.of("old_boot"));

    private final Job fishing = Job.builder("fishing").build();
    private final List<JobActionEvent> actions = new ArrayList<>();

    private ServerMock server;
    private WorldMock world;
    private PlayerMock player;
    private JobProgress progress;
    private FishingSpots spots;
    private CatchXpListener listener;
    private long now = 1000;
    /** The Rarity "the item registry" gives the next catch; null = a vanilla item. */
    private Rarity rarity;
    /** The id of that plugin item. */
    private String itemId = "test_item";

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("sea");
        player = server.addPlayer();
        player.teleport(new Location(world, 0, SEA + 1, 0));
        FakeSpotWorld water = new FakeSpotWorld();
        water.pool(-30, 30, -30, 30, 2);
        PlaceRegistry places = new PlaceRegistry();
        CorePlaces.registerAll(places);
        spots = new FishingSpots(places, SPOTS, w -> water, server::getOnlinePlayers, () -> now, new Random(1));
        player.getInventory().setItemInMainHand(new ItemStack(Material.FISHING_ROD));
        spots.beat(player);
        progress = new JobProgress(new MemoryStorage(), new LevelCurve(1000, 1.3), new LevelCurve(1000, 1.3));
        JobRegistry jobs = new JobRegistry();
        jobs.register(fishing);
        listener = new CatchXpListener(
                spots,
                CATCHES,
                stack -> Optional.ofNullable(rarity).map(each -> new RuneItem(itemId, each, Material.PAPER, itemId)),
                stack -> Optional.empty(),
                jobs,
                progress,
                new NamespacedKey("rune", "spot_family"));
        server.getPluginManager()
                .registerEvents(
                        new Listener() {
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

    private Location inSpot() {
        return spots.living().get(0).center();
    }

    private FishHookMock hook(Location at) {
        FishHookMock hook = new FishHookMock(server, UUID.randomUUID());
        hook.setLocation(at);
        return hook;
    }

    private void bite(FishHookMock hook) {
        listener.onFish(new PlayerFishEvent(player, null, hook, EquipmentSlot.HAND, PlayerFishEvent.State.BITE));
    }

    private void reel(FishHookMock hook, ItemStack stack) {
        Item caught = world.dropItem(hook.getLocation(), stack);
        listener.onFish(
                new PlayerFishEvent(player, caught, hook, EquipmentSlot.HAND, PlayerFishEvent.State.CAUGHT_FISH));
    }

    /** One bite and catch in the spot; returns the Fishing XP it gave. */
    private double fish(ItemStack stack) {
        double before = progress.jobXp(player.getUniqueId(), fishing);
        FishHookMock hook = hook(inSpot());
        bite(hook);
        reel(hook, stack);
        return progress.jobXp(player.getUniqueId(), fishing) - before;
    }

    @Test
    void aBetterRarityGivesMoreXp() {
        assertEquals(8, fish(new ItemStack(Material.COD)), 1e-6); // vanilla = Common
        double[] expected = {8, 14, 24, 40, 70};
        for (Rarity each : Rarity.values()) {
            rarity = each;
            assertEquals(expected[each.ordinal()], fish(new ItemStack(Material.PAPER)), 1e-6);
        }
    }

    @Test
    void junkGivesALittle() {
        assertEquals(2, fish(new ItemStack(Material.STICK)), 1e-6);
        ItemStack treasureRod = new ItemStack(Material.FISHING_ROD);
        treasureRod.addUnsafeEnchantment(Enchantment.LURE, 1);
        assertEquals(8, fish(treasureRod), 1e-6);
        // The old boot is a plugin item: junk by its id, though it has a Rarity.
        rarity = Rarity.COMMON;
        itemId = "old_boot";
        assertEquals(2, fish(new ItemStack(Material.PAPER)), 1e-6);
    }

    @Test
    void aCatchFiresAJobActionWithWhatWasCaught() {
        player.getInventory().setItemInMainHand(new ItemStack(Material.FISHING_ROD));
        rarity = Rarity.RARE;
        fish(new ItemStack(Material.SALMON));

        assertEquals(1, actions.size());
        JobActionEvent action = actions.getFirst();
        assertEquals(fishing, action.job());
        assertEquals(24, action.xp());
        assertEquals(Material.SALMON, action.caught().item().getType());
        assertEquals(Rarity.RARE, action.caught().rarity());
        assertFalse(action.caught().junk());
        assertEquals("ocean", action.caught().family());
        assertEquals(Material.FISHING_ROD, action.tool().getType());
    }

    @Test
    void aBiteStillCountsWhenItsSpotIsGone() {
        FishHookMock hook = hook(inSpot());
        bite(hook);
        now += 61 * 20;
        assertTrue(spots.at(hook.getLocation()).isEmpty());
        reel(hook, new ItemStack(Material.COD));
        assertEquals(1, actions.size());
    }

    @Test
    void noXpOutsideASpotOrInCreative() {
        FishHookMock outside = hook(inSpot().add(100, 0, 0));
        bite(outside);
        reel(outside, new ItemStack(Material.COD));

        player.setGameMode(GameMode.CREATIVE);
        fish(new ItemStack(Material.COD));

        assertEquals(0, progress.jobXp(player.getUniqueId(), fishing));
        assertTrue(actions.isEmpty());
    }

    private static final class MemoryStorage implements PlayerStorage {
        private final Map<String, String> values = new HashMap<>();

        @Override
        public Optional<String> get(UUID player, String key) {
            return Optional.ofNullable(values.get(player + "/" + key));
        }

        @Override
        public void set(UUID player, String key, String value) {
            values.put(player + "/" + key, value);
        }

        @Override
        public void remove(UUID player, String key) {
            values.remove(player + "/" + key);
        }
    }
}
