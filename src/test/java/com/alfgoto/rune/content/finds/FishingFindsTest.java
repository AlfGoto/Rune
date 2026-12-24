package com.alfgoto.rune.content.finds;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.content.jobs.FishingJobModule;
import com.alfgoto.rune.gameplay.finds.FindDroppedEvent;
import com.alfgoto.rune.gameplay.finds.FindRegistry;
import com.alfgoto.rune.gameplay.finds.FindSettings;
import com.alfgoto.rune.gameplay.finds.FindSource;
import com.alfgoto.rune.gameplay.fishing.FishingLoot;
import com.alfgoto.rune.gameplay.fishing.SpotFamily;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.FishHookMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** The Fishing Finds (docs/jobs/fishing.md, "Finds"). */
class FishingFindsTest {

    private static final Set<String> IDS = Set.of("black_pearl", "glowing_scale", "ember_scale", "golden_hook");

    private ServerMock server;
    private WorldMock world;
    private PlayerMock player;
    private RunePlugin plugin;
    private FishingLoot loot;
    private ItemRegistry items;
    private FindRegistry finds;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        // As in FishingLootTest: MockBukkit skips the test without populators and a player who joined first.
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
        loot = plugin.context().get(FishingLoot.class);
        items = plugin.context().get(ItemRegistry.class);
        finds = plugin.context().get(FindRegistry.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    /** How many of each Find (of any Job) come out of many catches in this family. */
    private Map<String, Integer> findsOf(SpotFamily family) {
        Random random = new Random(5);
        Map<String, Integer> counts = new HashMap<>();
        for (int i = 0; i < 100_000; i++) {
            items.of(loot.roll(player.getUniqueId(), family, 0, random).orElseThrow().icon())
                    .map(RuneItem::id)
                    .filter(finds::isFind)
                    .ifPresent(id -> counts.merge(id, 1, Integer::sum));
        }
        return counts;
    }

    @Test
    void eachFindOnlyComesFromItsFamilyAndTheGoldenHookFromAll() {
        assertEquals(Set.of("black_pearl", "golden_hook"), findsOf(SpotFamily.OCEAN).keySet());
        assertEquals(Set.of("glowing_scale", "golden_hook"), findsOf(SpotFamily.CAVE).keySet());
        assertEquals(Set.of("ember_scale", "golden_hook"), findsOf(SpotFamily.NETHER).keySet());
    }

    @Test
    void findsAreTwoCatchesInAHundredAndTheGoldenHookIsSuperRare() {
        Map<String, Integer> counts = findsOf(SpotFamily.OCEAN);
        int pearls = counts.get("black_pearl");
        int hooks = counts.get("golden_hook");
        assertEquals(2_000, pearls + hooks, 200);
        assertEquals(100, hooks, 40);
    }

    @Test
    void theFourFindsAreCatchFindsWithNoBonusXp() {
        FindSettings settings = FindSettings.from(plugin.getConfig().getConfigurationSection("finds"));
        for (String id : IDS) {
            assertEquals(Material.PAPER, items.find(id).orElseThrow().material(), id);
            assertTrue(finds.isFind(id), id);
        }
        // No block ever gives one.
        for (Material block : Material.values()) {
            assertTrue(finds.candidates(FindSource.CATCH, block, "ocean", 60).isEmpty(), block.name());
        }
        for (Rarity rarity : Rarity.normal()) {
            assertEquals(0, settings.bonusXp(FishingJobModule.FISHING.id(), rarity));
        }
    }

    @Test
    void aCaughtFindIsAnnouncedLikeEveryFind() {
        List<String> announced = new ArrayList<>();
        server.getPluginManager()
                .registerEvents(
                        new Listener() {
                            @EventHandler
                            public void onFind(FindDroppedEvent event) {
                                announced.add(event.find().id());
                            }
                        },
                        plugin);
        Location bobber = new Location(world, 0, 64, 0);
        FishHookMock hook = new FishHookMock(server, UUID.randomUUID());
        hook.setLocation(bobber);
        List<String> caught = new ArrayList<>();
        for (int i = 0; i < 2_000; i++) {
            Item item = world.dropItem(bobber, new ItemStack(Material.COD));
            server.getPluginManager()
                    .callEvent(new PlayerFishEvent(player, item, hook, PlayerFishEvent.State.CAUGHT_FISH));
            items.of(item.getItemStack())
                    .map(RuneItem::id)
                    .filter(IDS::contains)
                    .ifPresent(caught::add);
            item.remove();
        }
        assertTrue(!caught.isEmpty(), "about 40 Finds in 2000 catches");
        assertEquals(caught, announced);
    }
}
