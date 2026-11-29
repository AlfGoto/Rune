package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.blueprints.Blueprints;
import com.alfgoto.rune.gameplay.drops.TripleLogsListener;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.woodcutting.AxeTraits;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Item;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Heartwood Axe, Yggdrasil and Elder Axe (docs/jobs/woodcutting.md, #95). */
class SturdyLineAxesTest {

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

    private double total(String axe, String effect) {
        ItemStack stack = items.create(items.get(axe), 1);
        return Stacking.total(effect, loadout.sources(stack));
    }

    @Test
    void heartwoodIsNearlyUnbreakableAndSlow() {
        assertEquals(Rarity.EPIC, items.get("heartwood_axe").rarity());
        assertEquals(17, loadout.capacity(items.create(items.get("heartwood_axe"), 1)));
        assertEquals(95, total("heartwood_axe", "sturdy"));
        assertEquals(-20, total("heartwood_axe", "haste"));
    }

    @Test
    void yggdrasilHasAffinityEverywhereAndTheExtrasOfItsAxes() {
        assertEquals(Rarity.LEGENDARY, items.get("yggdrasil").rarity());
        assertEquals(18, loadout.capacity(items.create(items.get("yggdrasil"), 1)));
        assertEquals(25, total("yggdrasil", "trait_affinity_everywhere"));
        assertEquals(50, total("yggdrasil", AxeTraits.CLIMB_SPEED));
        assertEquals(6, total("yggdrasil", AxeTraits.FELLED_TREE_REGENERATION));
        assertEquals(8, total("yggdrasil", AxeTraits.STEM_FIRE_RESISTANCE));
        assertEquals(1, total("yggdrasil", AxeTraits.END_SLOW_FALLING));
        assertEquals(1, total("yggdrasil", AxeTraits.SHULKER_IMMUNITY));
        assertEquals(1, total("yggdrasil", AxeTraits.POWDER_SNOW_IMMUNITY));
    }

    @Test
    void elderAxeIsSturdyTriplesLogsAndRepairsItself() {
        assertEquals(Rarity.LEGENDARY, items.get("elder_axe").rarity());
        assertEquals(18, loadout.capacity(items.create(items.get("elder_axe"), 1)));
        assertEquals(95, total("elder_axe", "sturdy"));
        assertEquals(40, total("elder_axe", TripleLogsListener.ID));
        assertEquals(20, total("elder_axe", "haste"));
        assertEquals(0, total("elder_axe", "fortune"));
        assertEquals(2, total("elder_axe", AxeTraits.LEAF_SELF_REPAIR));
        assertEquals(0, total("heartwood_axe", AxeTraits.LEAF_SELF_REPAIR));
    }

    /** Breaks a log the way the server does: the break event, then the drop event. */
    private int logDrops(boolean placed) {
        PlayerMock player = server.addPlayer();
        ItemStack sure = items.create(
                items.register(RuneItem.tool(
                        "sure_elder_" + placed, Rarity.LEGENDARY, ToolKind.AXE, "test_rune",
                        ToolSpec.DEFAULT.withTrait("test_elder", 0, TraitBinding.always(TripleLogsListener.ID, 100)))),
                1);
        player.getInventory().setItemInMainHand(sure);
        Block block = server.addSimpleWorld("logs_" + placed).getBlockAt(0, 10, 0);
        block.setType(Material.OAK_LOG);
        if (placed) {
            plugin.context().get(BlockTracker.class).add(block, BlockTag.PLACED);
        }
        server.getPluginManager().callEvent(new BlockBreakEvent(block, player));
        Item dropped = block.getWorld().dropItem(block.getLocation(), new ItemStack(Material.OAK_LOG, 1));
        BlockDropItemEvent drops =
                new BlockDropItemEvent(block, block.getState(), player, new ArrayList<>(List.of(dropped)));
        server.getPluginManager().callEvent(drops);
        return drops.getItems().get(0).getItemStack().getAmount();
    }

    @Test
    void aNaturalLogIsTripledButAPlacedLogIsNot() {
        assertEquals(3, logDrops(false));
        assertEquals(1, logDrops(true), "a placed log must never be tripled (log duplicator)");
    }

    @Test
    void repairNeverGoesBelowZeroDamage() {
        assertEquals(8, AxeTraits.repairedDamage(10, 2));
        assertEquals(0, AxeTraits.repairedDamage(1, 2));
        assertEquals(10, AxeTraits.repairedDamage(10, -3));
    }

    @Test
    void recipesUseTheDocumentedIngredients() {
        assertEquals(18, book.find("heartwood_axe").orElseThrow().level());
        assertEquals(18, book.find("yggdrasil").orElseThrow().level());
        assertTrue(book.find("elder_axe").orElseThrow().blueprint());
        assertEquals(
                Map.of(Material.DIAMOND_BLOCK, 2L, Material.TOTEM_OF_UNDYING, 1L, Material.PAPER, 2L,
                        Material.WOODEN_AXE, 1L),
                counts("heartwood_axe"));
        assertEquals(
                Map.of(Material.BEACON, 2L, Material.PAPER, 1L, Material.WOODEN_AXE, 5L),
                counts("yggdrasil"));
        assertEquals(
                Map.of(Material.NETHERITE_BLOCK, 2L, Material.BEACON, 2L, Material.CREAKING_HEART, 1L,
                        Material.PAPER, 1L, Material.WOODEN_AXE, 1L),
                counts("elder_axe"));
        assertNotNull(server.getRecipe(book.key("elder_axe")));
    }

    @Test
    void theElderAxeBlueprintExists() {
        assertTrue(plugin.context().get(Blueprints.class).find("elder_axe").isPresent());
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
