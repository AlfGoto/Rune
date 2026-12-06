package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ToolStats;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class StarterShovelsTest {

    private ServerMock server;
    private RunePlugin plugin;
    private ItemRegistry items;
    private RecipeBook book;
    private ToolLoadout loadout;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        MockBukkit.getMock().getScheduler().performOneTick(); // Rune recipes reach the server one tick later
        items = plugin.context().get(ItemRegistry.class);
        book = plugin.context().get(RecipeBook.class);
        loadout = plugin.context().get(ToolLoadout.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private ItemStack shovel(String id) {
        return items.create(items.get(id), 1);
    }

    @Test
    void raritiesLevelsAndRecipesExist() {
        for (String id : new String[] {"flint_spade", "stone_spade"}) {
            assertEquals(Rarity.COMMON, items.get(id).rarity());
            assertEquals(2, book.find(id).orElseThrow().level());
            assertEquals("excavation", book.find(id).orElseThrow().job().id());
            assertNotNull(server.getRecipe(book.key(id)), id);
        }
    }

    @Test
    void recipesUseTheIngredientsOfTheDocs() {
        assertEquals(Map.of(Material.FLINT, 1L, Material.STICK, 2L), counts("flint_spade"));
        assertEquals(
                Map.of(Material.COBBLESTONE, 1L, Material.FLINT, 1L, Material.STICK, 1L), counts("stone_spade"));
    }

    @Test
    void capacityAndTraitsFollowTheDocs() {
        assertEquals(3, loadout.capacity(shovel("flint_spade")));
        assertEquals(2, loadout.capacity(shovel("stone_spade")));
        assertEquals(15, Stacking.total("fortune", loadout.sources(shovel("flint_spade"))));
        assertEquals(-10, Stacking.total("haste", loadout.sources(shovel("flint_spade"))));
        assertEquals(15, Stacking.total("haste", loadout.sources(shovel("stone_spade"))));
    }

    @Test
    void statsComeFromTheConfig() {
        ToolStats flint = items.toolStats(items.get("flint_spade")).orElseThrow();
        assertEquals(4f, flint.speed());
        assertEquals(131, flint.durability());
        assertEquals(3.5, flint.damage());
        assertEquals(1.0, flint.attackSpeed());
        assertEquals(100, items.toolStats(items.get("stone_spade")).orElseThrow().durability());
    }

    @Test
    void genericRunesFitShovels() {
        RuneRegistry runes = plugin.context().get(RuneRegistry.class);
        for (String id : new String[] {"haste", "sturdy", "fortune", "magnet", "smelt", "cache_hunter", "silk_touch"}) {
            assertTrue(runes.get(id).fits().contains(Fit.SHOVEL), id);
        }
    }

    @Test
    void gridsMatchTheSpadeRecipes() {
        ItemStack f = new ItemStack(Material.FLINT);
        ItemStack s = new ItemStack(Material.STICK);
        ItemStack c = new ItemStack(Material.COBBLESTONE);
        ItemStack[] flint = new ItemStack[9];
        flint[1] = f;
        flint[4] = s;
        flint[7] = s;
        assertEquals("flint_spade", book.match(flint).orElseThrow().id());
        ItemStack[] stone = new ItemStack[9];
        stone[0] = c;
        stone[3] = f;
        stone[6] = s;
        assertEquals("stone_spade", book.match(stone).orElseThrow().id());
    }

    @Test
    void ironboundShovelIsAnUpgradeOfTheFlintSpade() {
        assertEquals(Rarity.UNCOMMON, items.get("ironbound_shovel").rarity());
        assertEquals(5, book.find("ironbound_shovel").orElseThrow().level());
        assertEquals("excavation", book.find("ironbound_shovel").orElseThrow().job().id());
        assertEquals(8, loadout.capacity(shovel("ironbound_shovel")));
        assertEquals(500, items.toolStats(items.get("ironbound_shovel")).orElseThrow().durability());
        assertEquals(4.5, items.toolStats(items.get("ironbound_shovel")).orElseThrow().damage());
        assertEquals(3L, counts("ironbound_shovel").get(Material.IRON_INGOT));
    }

    @Test
    void beachShovelHasBeachAffinityAndDolphinsGrace() {
        assertEquals(Rarity.UNCOMMON, items.get("beach_shovel").rarity());
        assertEquals(6, book.find("beach_shovel").orElseThrow().level());
        assertEquals("excavation", book.find("beach_shovel").orElseThrow().job().id());
        assertNotNull(server.getRecipe(book.key("beach_shovel")));
        assertEquals(6, loadout.capacity(shovel("beach_shovel")));
        assertEquals(250, items.toolStats(items.get("beach_shovel")).orElseThrow().durability());
        assertTrue(Stacking.total("affinity_beach", loadout.sources(shovel("beach_shovel"))) > 0);
        assertEquals(1, Stacking.total("water_stride", loadout.sources(shovel("beach_shovel"))));
        assertEquals(4L, counts("beach_shovel").get(Material.SAND));
        assertEquals(1L, counts("beach_shovel").get(Material.NAUTILUS_SHELL));
    }

    @Test
    void sappersShovelIsNearlyUnbreakableAndSlow() {
        assertEquals(Rarity.EPIC, items.get("sappers_shovel").rarity());
        assertEquals(18, book.find("sappers_shovel").orElseThrow().level());
        assertEquals("excavation", book.find("sappers_shovel").orElseThrow().job().id());
        assertEquals(17, loadout.capacity(shovel("sappers_shovel")));
        assertEquals(95, Stacking.total("sturdy", loadout.sources(shovel("sappers_shovel"))));
        assertEquals(-20, Stacking.total("haste", loadout.sources(shovel("sappers_shovel"))));
        assertEquals(2L, counts("sappers_shovel").get(Material.DIAMOND_BLOCK));
        assertEquals(1L, counts("sappers_shovel").get(Material.TOTEM_OF_UNDYING));
    }

    private Map<Material, Long> counts(String id) {
        ShapedRecipe recipe = (ShapedRecipe) server.getRecipe(book.key(id));
        Map<Material, Long> counts = new HashMap<>();
        for (String row : recipe.getShape()) {
            for (char c : row.toCharArray()) {
                if (c != ' ') {
                    counts.merge(recipe.getIngredientMap().get(c).getType(), 1L, Long::sum);
                }
            }
        }
        return counts;
    }
}
