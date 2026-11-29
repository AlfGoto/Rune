package com.alfgoto.rune.gameplay.drops;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.blueprints.Blueprints;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.durability.DarknessRepair;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.gameplay.runes.SpeedBonuses;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Item;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Worldpick and Briseroc. */
class LegendaryPickaxesTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private World world;
    private ItemRegistry items;
    private ToolLoadout loadout;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        MockBukkit.getMock().getScheduler().performOneTick();
        world = server.addSimpleWorld("legendary");
        items = plugin.context().get(ItemRegistry.class);
        loadout = plugin.context().get(ToolLoadout.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private BlockDropItemEvent breakOre(ItemStack tool, Material ore, Material drop, int amount) {
        player.getInventory().setItemInMainHand(tool);
        Block block = world.getBlockAt(0, 10, 0);
        block.setType(ore);
        Item dropped = world.dropItem(block.getLocation(), new ItemStack(drop, amount));
        BlockDropItemEvent event =
                new BlockDropItemEvent(block, block.getState(), player, new ArrayList<>(List.of(dropped)));
        server.getPluginManager().callEvent(event);
        return event;
    }

    @Test
    void rarityTraitsAndRecipes() {
        assertEquals(Rarity.LEGENDARY, items.get("worldpick").rarity());
        assertEquals(Rarity.LEGENDARY, items.get("briseroc").rarity());
        var worldpick = loadout.sources(items.create(items.get("worldpick"), 1));
        var briseroc = loadout.sources(items.create(items.get("briseroc"), 1));
        assertEquals(25, Stacking.total("trait_affinity_everywhere", worldpick));
        assertEquals(40, Stacking.total("triple_ores", briseroc));
        assertEquals(20, Stacking.total("haste", briseroc));
        assertEquals(95, Stacking.total("sturdy", briseroc));
        assertEquals(2, Stacking.total("darkness_repair", briseroc));
        RecipeBook book = plugin.context().get(RecipeBook.class);
        assertTrue(book.find("worldpick").isPresent());
        assertTrue(book.find("briseroc").orElseThrow().blueprint());
        assertTrue(plugin.context().get(Blueprints.class).find("briseroc").isPresent());
    }

    @Test
    void worldpickGivesAffinityInEveryPlace() {
        ItemStack worldpick = items.create(items.get("worldpick"), 1);
        player.getInventory().setItemInMainHand(worldpick);
        Block block = world.getBlockAt(0, 10, 0);
        assertEquals(25, plugin.context().get(SpeedBonuses.class).percent(worldpick, player, block));
    }

    @Test
    void tripleOresTriplesTheDropsOfAnOre() {
        ItemStack sure = items.create(
                items.register(RuneItem.tool(
                        "sure_briseroc", Rarity.LEGENDARY, ToolKind.PICKAXE, "test_rune",
                        ToolSpec.DEFAULT.withTrait("test_briseroc", 0, TraitBinding.always("triple_ores", 100)))),
                1);
        BlockDropItemEvent ore = breakOre(sure, Material.DIAMOND_ORE, Material.DIAMOND, 1);
        assertEquals(3, ore.getItems().get(0).getItemStack().getAmount());
        BlockDropItemEvent stone = breakOre(sure, Material.STONE, Material.COBBLESTONE, 1);
        assertEquals(1, stone.getItems().get(0).getItemStack().getAmount());
    }

    @Test
    void tripleOresNeedsARuneTool() {
        BlockDropItemEvent event =
                breakOre(new ItemStack(Material.DIAMOND_PICKAXE), Material.DIAMOND_ORE, Material.DIAMOND, 1);
        assertEquals(1, event.getItems().get(0).getItemStack().getAmount());
    }

    @Test
    void darknessRepairDoesNothingInTheLight() {
        ItemStack briseroc = items.create(items.get("briseroc"), 1);
        Damageable meta = (Damageable) briseroc.getItemMeta();
        meta.setDamage(10);
        briseroc.setItemMeta(meta);
        player.getInventory().setItemInMainHand(briseroc);
        player.teleport(world.getBlockAt(0, 10, 0).getLocation());
        new DarknessRepair(plugin, items, loadout).run();
        int damage = ((Damageable) player.getInventory().getItemInMainHand().getItemMeta()).getDamage();
        // MockBukkit reports full light everywhere and cannot set it, so only the light case is testable here:
        // no repair. The dark case (2 points per second) is checked in game (see the PR's How to test).
        assertEquals(10, damage, "no repair in the light");
    }
}
