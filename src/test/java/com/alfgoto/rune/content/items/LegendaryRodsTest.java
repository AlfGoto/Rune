package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.blueprints.Blueprints;
import com.alfgoto.rune.gameplay.crafting.Ingredient;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.fishing.LavaFishingModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolStats;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.bukkit.Material;
import org.bukkit.generator.BlockPopulator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** The Legendary rods (docs/jobs/fishing/legendary-rods.md). */
class LegendaryRodsTest {

    private static final Set<String> WATER_EPICS = Set.of("stormreel_rod", "moonlit_rod", "maelstrom_rod");
    private static final Set<String> ALL_EPICS =
            Set.of("stormreel_rod", "moonlit_rod", "maelstrom_rod", "inferno_rod");

    private RunePlugin plugin;
    private PlayerMock player;
    private ItemRegistry items;
    private RecipeBook book;

    @BeforeEach
    void setUp() {
        ServerMock server = MockBukkit.mock();
        // MockBukkit SKIPS a test on what it lacks: the player joins before the plugin loads (no getVirtualHost for
        // the pack join listener), in a world that has populators (Custom ores).
        WorldMock world = new WorldMock() {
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
        book = plugin.context().get(RecipeBook.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    /** The ids of the rods a recipe consumes. */
    private Set<String> consumedRods(String id) {
        return book.find(id).orElseThrow().ingredients().values().stream()
                .filter(Ingredient::isRune)
                .map(Ingredient::itemId)
                .filter(each -> items.get(each).toolSpec().isPresent())
                .collect(Collectors.toSet());
    }

    /** The value of one effect in the Trait of an item. */
    private double trait(RuneItem item, String effect) {
        return item.toolSpec().orElseThrow().traitBindings().stream()
                .filter(binding -> binding.effectId().equals(effect))
                .mapToDouble(TraitBinding::value)
                .sum();
    }

    /** Every Trait bonus of {@code weaker} is at least as high on {@code stronger}, and so are its tool stats. */
    private void assertNeverWeaker(String stronger, String weaker) {
        RuneItem strong = items.get(stronger);
        RuneItem weak = items.get(weaker);
        for (TraitBinding binding : weak.toolSpec().orElseThrow().traitBindings()) {
            String effect = binding.effectId();
            assertTrue(trait(strong, effect) >= trait(weak, effect), stronger + " < " + weaker + ": " + effect);
        }
        ToolStats high = items.toolStats(strong).orElseThrow();
        ToolStats low = items.toolStats(weak).orElseThrow();
        assertTrue(high.durability() >= low.durability(), stronger);
        assertTrue(high.slots() >= low.slots(), stronger);
        assertTrue(high.capacity() >= low.capacity(), stronger);
    }

    @Test
    void eachLegendaryConsumesTheEpicRodsOfItsLinesAHookAndACore() {
        assertEquals(WATER_EPICS, consumedRods("tidecaller"));
        assertEquals(ALL_EPICS, consumedRods("worldfisher"));
        for (String id : List.of("tidecaller", "worldfisher")) {
            Set<String> runeIds = book.find(id).orElseThrow().ingredients().values().stream()
                    .filter(Ingredient::isRune)
                    .map(Ingredient::itemId)
                    .collect(Collectors.toSet());
            assertTrue(runeIds.containsAll(Set.of("golden_hook", "legendary_core")), id);
            RuneItem item = items.get(id);
            assertEquals(Rarity.LEGENDARY, item.rarity(), id);
            assertEquals(Material.FISHING_ROD, item.material(), id);
            assertEquals(ToolKind.FISHING_ROD, item.toolSpec().orElseThrow().kind(), id);
            assertTrue(book.find(id).orElseThrow().blueprint(), id);
            assertTrue(plugin.context().get(Blueprints.class).find(id).isPresent(), id);
        }
    }

    @Test
    void aLegendaryIsNeverWeakerThanTheRodsItConsumes() {
        for (String id : List.of("tidecaller", "worldfisher")) {
            consumedRods(id).forEach(rod -> assertNeverWeaker(id, rod));
        }
        assertNeverWeaker("worldfisher", "tidecaller");
    }

    @Test
    void onlyWorldfisherFishesInLava() {
        ActiveEffects effects = plugin.context().get(ActiveEffects.class);
        player.getInventory().setItemInMainHand(items.create(items.get("tidecaller"), 1));
        assertEquals(0, Stacking.total(LavaFishingModule.EFFECT, effects.tool(player)), 1e-9);
        player.getInventory().setItemInMainHand(items.create(items.get("worldfisher"), 1));
        assertTrue(Stacking.total(LavaFishingModule.EFFECT, effects.tool(player)) > 0);
    }
}
