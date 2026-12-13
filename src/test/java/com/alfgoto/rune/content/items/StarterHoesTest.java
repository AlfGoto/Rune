package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.drops.BountifulGourdsListener;
import com.alfgoto.rune.gameplay.drops.DoubleHarvestListener;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ToolKind;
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

class StarterHoesTest {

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

    private ItemStack hoe(String id) {
        return items.create(items.get(id), 1);
    }

    @Test
    void raritiesLevelsAndRecipesExist() {
        for (String id : new String[] {"flint_hoe", "stone_hoe"}) {
            assertEquals(Rarity.COMMON, items.get(id).rarity());
            assertEquals(2, book.find(id).orElseThrow().level());
            assertEquals("farming", book.find(id).orElseThrow().job().id());
            assertNotNull(server.getRecipe(book.key(id)), id);
        }
    }

    @Test
    void recipesUseTheIngredientsOfTheDocs() {
        assertEquals(Map.of(Material.FLINT, 2L, Material.STICK, 2L), counts("flint_hoe"));
        assertEquals(
                Map.of(Material.COBBLESTONE, 2L, Material.FLINT, 1L, Material.STICK, 2L), counts("stone_hoe"));
    }

    @Test
    void capacityAndTraitsFollowTheDocs() {
        assertEquals(3, loadout.capacity(hoe("flint_hoe")));
        assertEquals(2, loadout.capacity(hoe("stone_hoe")));
        assertEquals(15, Stacking.total("fortune", loadout.sources(hoe("flint_hoe"))));
        assertEquals(-10, Stacking.total("efficiency", loadout.sources(hoe("flint_hoe"))));
        assertEquals(15, Stacking.total("efficiency", loadout.sources(hoe("stone_hoe"))));
    }

    @Test
    void statsComeFromTheConfig() {
        ToolStats flint = items.toolStats(items.get("flint_hoe")).orElseThrow();
        assertEquals(ToolKind.HOE, flint.kind());
        assertEquals(4f, flint.speed());
        assertEquals(131, flint.durability());
        assertEquals(1.0, flint.damage());
        assertEquals(2.0, flint.attackSpeed());
        assertEquals(100, items.toolStats(items.get("stone_hoe")).orElseThrow().durability());
    }

    @Test
    void hoesMineHoeBlocksAndSlowCrops() {
        for (Material block : new Material[] {
            Material.HAY_BLOCK, Material.DRIED_KELP_BLOCK, Material.OAK_LEAVES, Material.NETHER_WART_BLOCK,
            Material.WARPED_WART_BLOCK, Material.SHROOMLIGHT, Material.SCULK, Material.MOSS_BLOCK,
            Material.SPONGE, Material.TARGET, Material.PUMPKIN, Material.MELON, Material.COCOA, Material.CACTUS,
            Material.BAMBOO
        }) {
            assertTrue(ToolKind.HOE.mineable().contains(block), block.name());
        }
        assertFalse(ToolKind.HOE.mineable().contains(Material.STONE));
        assertFalse(ToolKind.HOE.mineable().contains(Material.OAK_LOG));
    }

    @Test
    void genericRunesFitHoesButSilkTouchDoesNot() {
        RuneRegistry runes = plugin.context().get(RuneRegistry.class);
        for (String id : new String[] {"efficiency", "unbreaking", "fortune", "magnet", "smelt", "cache_hunter"}) {
            assertTrue(runes.get(id).fits().contains(Fit.HOE), id);
        }
        assertFalse(runes.get("silk_touch").fits().contains(Fit.HOE));
    }

    @Test
    void gridsMatchTheHoeRecipes() {
        ItemStack f = new ItemStack(Material.FLINT);
        ItemStack s = new ItemStack(Material.STICK);
        ItemStack c = new ItemStack(Material.COBBLESTONE);
        ItemStack[] flint = new ItemStack[9];
        flint[0] = f;
        flint[1] = f;
        flint[4] = s;
        flint[7] = s;
        assertEquals("flint_hoe", book.match(flint).orElseThrow().id());
        ItemStack[] stone = new ItemStack[9];
        stone[0] = c;
        stone[1] = c;
        stone[2] = f;
        stone[4] = s;
        stone[7] = s;
        assertEquals("stone_hoe", book.match(stone).orElseThrow().id());
    }

    @Test
    void farmersHoeIsAPlainVeryDurableUpgradeOfTheFlintHoe() {
        assertEquals(Rarity.UNCOMMON, items.get("farmers_hoe").rarity());
        assertEquals(5, book.find("farmers_hoe").orElseThrow().level());
        assertEquals("farming", book.find("farmers_hoe").orElseThrow().job().id());
        assertNotNull(server.getRecipe(book.key("farmers_hoe")));
        assertEquals(8, loadout.capacity(hoe("farmers_hoe")));
        ToolStats stats = items.toolStats(items.get("farmers_hoe")).orElseThrow();
        assertEquals(ToolKind.HOE, stats.kind());
        assertEquals(500, stats.durability());
        assertEquals(6f, stats.speed());
        assertEquals(3.0, stats.attackSpeed());
        ItemStack grid[] = new ItemStack[9];
        grid[0] = new ItemStack(Material.IRON_INGOT);
        grid[1] = new ItemStack(Material.IRON_INGOT);
        grid[2] = new ItemStack(Material.IRON_INGOT);
        grid[3] = items.create(items.get("reinforced_handle"), 1);
        grid[4] = hoe("flint_hoe");
        grid[5] = new ItemStack(Material.HAY_BLOCK);
        assertEquals("farmers_hoe", book.match(grid).orElseThrow().id());
    }

    @Test
    void hornOfPlentyIsALegendaryHoeWithTheCornucopiaExtras() {
        assertEquals(Rarity.LEGENDARY, items.get("horn_of_plenty").rarity());
        assertEquals(18, loadout.capacity(hoe("horn_of_plenty")));
        assertEquals(ToolKind.HOE, items.toolStats(items.get("horn_of_plenty")).orElseThrow().kind());
        assertEquals("farming", book.find("horn_of_plenty").orElseThrow().job().id());
        assertEquals(50, Stacking.total(BountifulGourdsListener.ID, loadout.sources(hoe("horn_of_plenty"))));
        assertEquals(20, Stacking.total(DoubleHarvestListener.ID, loadout.sources(hoe("horn_of_plenty"))));
        assertEquals(95, Stacking.total("unbreaking", loadout.sources(hoe("horn_of_plenty"))));
        assertEquals(20, Stacking.total("efficiency", loadout.sources(hoe("horn_of_plenty"))));
    }

    @Test
    void cornucopiaHoeIsARareUpgradeOfTheFarmersHoe() {
        assertEquals(Rarity.RARE, items.get("cornucopia_hoe").rarity());
        assertEquals(12, book.find("cornucopia_hoe").orElseThrow().level());
        assertEquals("farming", book.find("cornucopia_hoe").orElseThrow().job().id());
        assertNotNull(server.getRecipe(book.key("cornucopia_hoe")));
        assertEquals(10, loadout.capacity(hoe("cornucopia_hoe")));
        assertEquals(ToolKind.HOE, items.toolStats(items.get("cornucopia_hoe")).orElseThrow().kind());
        assertEquals(
                50, Stacking.total(BountifulGourdsListener.ID, loadout.sources(hoe("cornucopia_hoe"))));
        ItemStack[] grid = new ItemStack[9];
        grid[0] = new ItemStack(Material.MELON);
        grid[1] = new ItemStack(Material.DIAMOND);
        grid[2] = new ItemStack(Material.PUMPKIN);
        grid[3] = items.create(items.get("gem_setting"), 1);
        grid[4] = hoe("farmers_hoe");
        grid[5] = items.create(items.get("golden_melon_seeds"), 1);
        grid[7] = items.create(items.get("golden_pumpkin_seeds"), 1);
        assertEquals("cornucopia_hoe", book.match(grid).orElseThrow().id());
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
