package com.alfgoto.rune.gameplay.farming;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.customblocks.CustomBlocks;
import com.alfgoto.rune.foundations.triggers.BreakCause;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Crop Replant: a mature crop goes back at age 0 using one seed from the inventory; none, no replant. */
class CropReplantListenerTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private World world;
    private ItemRegistry items;
    private CropReplantListener listener;
    private Block crop;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        world = server.addSimpleWorld("replant_crop");
        items = plugin.context().get(ItemRegistry.class);
        listener = new CropReplantListener(
                plugin, items, plugin.context().get(ActiveEffects.class), plugin.context().get(CustomBlocks.class));
        world.getBlockAt(0, 9, 0).setType(Material.FARMLAND);
        crop = world.getBlockAt(0, 10, 0);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private ItemStack hoe(boolean withReplant) {
        ItemStack tool = items.create(
                items.register(RuneItem.tool(
                        "replant_hoe_" + withReplant, Rarity.EPIC, ToolKind.HOE, "test_rune", ToolSpec.DEFAULT)),
                1);
        if (withReplant) {
            plugin.context()
                    .get(ToolLoadout.class)
                    .install(tool, plugin.context().get(RuneRegistry.class).get("replant"), 1);
        }
        return tool;
    }

    /** The crop stands at the given age when the break event is seen (a real break event fires before removal). */
    private void harvest(ItemStack tool, int age) {
        player.getInventory().setItemInMainHand(tool);
        crop.setType(Material.WHEAT);
        Ageable data = (Ageable) crop.getBlockData();
        data.setAge(age);
        crop.setBlockData(data);
        listener.onBlockBreak(new RuneBlockBreakEvent(player, crop, BreakCause.TOOL, tool));
        crop.setType(Material.AIR);
        server.getScheduler().performOneTick();
    }

    private int seeds() {
        return player.getInventory().all(Material.WHEAT_SEEDS).values().stream()
                .mapToInt(ItemStack::getAmount)
                .sum();
    }

    @Test
    void replantsAtAgeZeroUsingOneSeed() {
        player.getInventory().addItem(new ItemStack(Material.WHEAT_SEEDS, 3));
        harvest(hoe(true), 7);
        assertEquals(Material.WHEAT, crop.getType());
        assertEquals(0, ((Ageable) crop.getBlockData()).getAge());
        assertEquals(2, seeds());
    }

    @Test
    void noSeedMeansNoReplant() {
        harvest(hoe(true), 7);
        assertEquals(Material.AIR, crop.getType());
    }

    @Test
    void youngCropsAreNotReplanted() {
        player.getInventory().addItem(new ItemStack(Material.WHEAT_SEEDS, 3));
        harvest(hoe(true), 3);
        assertEquals(Material.AIR, crop.getType());
        assertEquals(3, seeds());
    }

    @Test
    void withoutTheRuneNothingIsPlanted() {
        player.getInventory().addItem(new ItemStack(Material.WHEAT_SEEDS, 3));
        harvest(hoe(false), 7);
        assertEquals(Material.AIR, crop.getType());
        assertEquals(3, seeds());
    }

    @Test
    void creativePlayersPayNothing() {
        player.setGameMode(GameMode.CREATIVE);
        harvest(hoe(true), 7);
        assertEquals(Material.WHEAT, crop.getType());
    }

    @Test
    void nothingIsTakenWhereTheCropCannotStand() {
        world.getBlockAt(0, 9, 0).setType(Material.STONE);
        player.getInventory().addItem(new ItemStack(Material.WHEAT_SEEDS, 3));
        harvest(hoe(true), 7);
        assertEquals(Material.AIR, crop.getType());
        assertEquals(3, seeds());
    }
}
