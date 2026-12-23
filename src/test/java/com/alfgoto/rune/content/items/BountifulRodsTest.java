package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.content.jobs.FishingJobModule;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.fishing.FishingCatchEvent;
import com.alfgoto.rune.gameplay.fishing.FishingLoot;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.quests.QuestTracker;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.IndestructibleItems;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.FishHookMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** The Bountiful rods: several catches in one reel-in (docs/jobs/fishing/bountiful-rods.md). */
class BountifulRodsTest {

    private static final List<String> RODS = List.of("twin_rod", "trawler_rod", "shoal_rod", "maelstrom_rod");

    private final List<JobActionEvent> actions = new ArrayList<>();
    private final List<FishingCatchEvent> catches = new ArrayList<>();

    private ServerMock server;
    private WorldMock world;
    private PlayerMock player;
    private RunePlugin plugin;
    private ItemRegistry items;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        // As in FishingLootTest: the player joins before the plugin loads, in a world that has populators.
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
        items = plugin.context().get(ItemRegistry.class);
        // A fished Rune is kept for ever, and MockBukkit cannot do that (it would SKIP the test).
        for (var registered : ItemSpawnEvent.getHandlerList().getRegisteredListeners()) {
            if (registered.getListener() instanceof IndestructibleItems) {
                ItemSpawnEvent.getHandlerList().unregister(registered.getListener());
            }
        }
        // A random Quest could end during the 100 reel-ins and add its own Job XP: no Quest progress here.
        for (var registered : JobActionEvent.getHandlerList().getRegisteredListeners()) {
            if (registered.getListener() instanceof QuestTracker) {
                JobActionEvent.getHandlerList().unregister(registered.getListener());
            }
        }
        server.getPluginManager()
                .registerEvents(
                        new Listener() {
                            @EventHandler
                            public void onAction(JobActionEvent event) {
                                actions.add(event);
                            }

                            @EventHandler
                            public void onCatch(FishingCatchEvent event) {
                                catches.add(event);
                            }
                        },
                        MockBukkit.createMockPlugin());
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private void hold(String rod) {
        player.getInventory().setItemInMainHand(items.create(items.get(rod), 1));
        plugin.context().get(ActiveEffects.class).refresh(player);
    }

    /** One reel-in on a bite in an ocean spot; returns the item vanilla gives. */
    private Item reel() {
        FishHookMock hook = new FishHookMock(server, UUID.randomUUID());
        hook.setLocation(new Location(world, 4, 70, 4));
        hook.getPersistentDataContainer()
                .set(new NamespacedKey(plugin, "spot_family"), PersistentDataType.STRING, "ocean");
        Item item = world.dropItem(hook.getLocation(), new ItemStack(Material.COD));
        server.getPluginManager()
                .callEvent(new PlayerFishEvent(
                        player, item, hook, EquipmentSlot.HAND, PlayerFishEvent.State.CAUGHT_FISH));
        return item;
    }

    @Test
    void aMaelstromRodBringsTwoOrThreeFullCatchesEachWithItsXp() {
        hold("maelstrom_rod");
        Job fishing = FishingJobModule.FISHING;
        JobProgress progress = plugin.context().get(JobProgress.class);
        Set<Integer> sizes = new HashSet<>();
        for (int i = 0; i < 100; i++) {
            actions.clear();
            catches.clear();
            double before = progress.jobXp(player.getUniqueId(), fishing);
            int itemsBefore = world.getEntitiesByClass(Item.class).size();
            reel();
            int count = catches.size();
            sizes.add(count);
            // Each catch is one item in the air, one Job action (Quests, Mastery) and its XP.
            assertEquals(count, world.getEntitiesByClass(Item.class).size() - itemsBefore);
            assertEquals(count, actions.size());
            double xp = actions.stream().mapToDouble(JobActionEvent::xp).sum();
            assertEquals(xp, progress.jobXp(player.getUniqueId(), fishing) - before, 1e-6);
        }
        assertEquals(Set.of(2, 3), sizes);
    }

    @Test
    void aVanillaRodBringsOneCatch() {
        player.getInventory().setItemInMainHand(new ItemStack(Material.FISHING_ROD));
        plugin.context().get(ActiveEffects.class).refresh(player);
        reel();
        assertEquals(1, catches.size());
        assertEquals(1, actions.size());
    }

    @Test
    void neverMoreThanThreeCatches() {
        FishingLoot loot = plugin.context().get(FishingLoot.class);
        loot.addExtraCatchChance(fisher -> 500);
        assertEquals(2, loot.extraCatches(player, new Random(1)));
    }

    @Test
    void eachRodIsBetterAndUpgradesTheOneBefore() {
        RecipeBook book = plugin.context().get(RecipeBook.class);
        double before = 0;
        String previous = null;
        for (String id : RODS) {
            double chance = plugin.context().config().traitNumber(id, "extra_catch_percent");
            assertTrue(chance > before, id);
            before = chance;
            CraftingRecipe recipe = book.find(id).orElseThrow();
            assertTrue(recipe.blueprint(), id);
            if (previous != null) {
                String parent = previous;
                assertTrue(
                        recipe.ingredients().values().stream()
                                .anyMatch(each -> each.isRune() && each.itemId().equals(parent)),
                        id);
            }
            previous = id;
        }
        for (String id : List.of("shoal_rod", "maelstrom_rod")) {
            assertTrue(
                    book.find(id).orElseThrow().ingredients().values().stream()
                            .anyMatch(each -> each.isRune() && each.itemId().equals("glowing_scale")),
                    id);
        }
    }
}
