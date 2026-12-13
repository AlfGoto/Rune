package com.alfgoto.rune.gameplay.woodcutting;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.triggers.TreeFelled;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import java.util.List;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Tree Replant: one sapling of the right wood type from the inventory; none, no replant. */
class ReplantListenerTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private World world;
    private ItemRegistry items;
    private ReplantListener listener;
    private ItemStack axe;
    private Block base;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        world = server.addSimpleWorld("replant_tree");
        items = plugin.context().get(ItemRegistry.class);
        listener = new ReplantListener(plugin, items, plugin.context().get(ActiveEffects.class));
        world.getBlockAt(0, 9, 0).setType(Material.GRASS_BLOCK);
        base = world.getBlockAt(0, 10, 0);
        base.setType(Material.AIR);
        axe = axe(true);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private ItemStack axe(boolean withReplant) {
        ItemStack tool = items.create(
                items.register(RuneItem.tool(
                        "replant_axe_" + withReplant, Rarity.EPIC, ToolKind.AXE, "test_rune", ToolSpec.DEFAULT)),
                1);
        if (withReplant) {
            plugin.context()
                    .get(ToolLoadout.class)
                    .install(tool, plugin.context().get(RuneRegistry.class).get("replant"), 1);
        }
        return tool;
    }

    private void fell(ItemStack tool, Material lastLog) {
        player.getInventory().setItemInMainHand(tool);
        Block last = world.getBlockAt(0, 11, 0);
        last.setType(lastLog);
        listener.onTreeFelled(new TreeFelled(player, last, tool, List.of(base)));
        server.getScheduler().performOneTick();
    }

    private int count(Material material) {
        return player.getInventory().all(material).values().stream()
                .mapToInt(ItemStack::getAmount)
                .sum();
    }

    @Test
    void plantsTheMatchingSaplingFromTheInventory() {
        player.getInventory().addItem(new ItemStack(Material.BIRCH_SAPLING, 3), new ItemStack(Material.OAK_SAPLING, 2));
        fell(axe, Material.BIRCH_LOG);
        assertEquals(Material.BIRCH_SAPLING, base.getType());
        assertEquals(2, count(Material.BIRCH_SAPLING));
        assertEquals(2, count(Material.OAK_SAPLING));
    }

    @Test
    void noSaplingInTheInventoryMeansNoReplant() {
        player.getInventory().addItem(new ItemStack(Material.OAK_SAPLING, 2));
        fell(axe, Material.BIRCH_LOG);
        assertEquals(Material.AIR, base.getType());
        assertEquals(2, count(Material.OAK_SAPLING));
    }

    @Test
    void withoutTheRuneNothingIsPlantedAndNothingTaken() {
        player.getInventory().addItem(new ItemStack(Material.BIRCH_SAPLING, 3));
        fell(axe(false), Material.BIRCH_LOG);
        assertEquals(Material.AIR, base.getType());
        assertEquals(3, count(Material.BIRCH_SAPLING));
    }

    @Test
    void creativePlayersPayNothing() {
        player.setGameMode(GameMode.CREATIVE);
        fell(axe, Material.BIRCH_LOG);
        assertEquals(Material.BIRCH_SAPLING, base.getType());
    }

    @Test
    void nothingIsTakenWhereTheSaplingCannotStand() {
        world.getBlockAt(0, 9, 0).setType(Material.STONE);
        player.getInventory().addItem(new ItemStack(Material.BIRCH_SAPLING, 3));
        fell(axe, Material.BIRCH_LOG);
        assertEquals(Material.AIR, base.getType());
        assertEquals(3, count(Material.BIRCH_SAPLING));
    }
}
