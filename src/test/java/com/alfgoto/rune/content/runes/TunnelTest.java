package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.triggers.BreakCause;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.foundations.triggers.Triggers;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Tunnel: the shape per Rank, shovel blocks only, sneaking digs one block, only a tool break starts it. */
class TunnelTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private World world;
    private ItemRegistry items;
    private RuneRegistry runes;
    private ToolLoadout loadout;
    private final List<Block> broken = new ArrayList<>();
    private int shovels;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        world = server.addSimpleWorld("tunnel");
        items = plugin.context().get(ItemRegistry.class);
        runes = plugin.context().get(RuneRegistry.class);
        loadout = plugin.context().get(ToolLoadout.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private ItemStack shovel(int rank) {
        ItemStack shovel = items.create(
                items.register(RuneItem.tool(
                        "tunnel_shovel_" + shovels++, Rarity.EPIC, ToolKind.SHOVEL, "test_rune", ToolSpec.DEFAULT)),
                1);
        assertEquals(ToolLoadout.Result.INSTALLED, loadout.install(shovel, runes.get("tunnel"), rank));
        return shovel;
    }

    private void dig(Block block, ItemStack tool, BreakCause cause) {
        BlockBreaker multi = new BlockBreaker(plugin.context().get(Triggers.class), (p, b) -> {
            broken.add(b);
            b.setType(Material.AIR);
            return true;
        });
        TunnelListener listener = new TunnelListener(items, plugin.context().get(ActiveEffects.class), multi, stack -> false);
        player.getInventory().setItemInMainHand(tool);
        listener.onBlockBreak(new RuneBlockBreakEvent(player, block, cause, tool));
    }

    /** A wall of dirt in the plane z = 0 (a block dug from the south side, face SOUTH). */
    private void wall() {
        for (int x = -3; x <= 3; x++) {
            for (int y = 8; y <= 14; y++) {
                world.getBlockAt(x, y, 0).setType(Material.DIRT);
            }
        }
    }

    @Test
    void theRuneIsEpicShovelOnlyWithThreeRanks() {
        var rune = runes.get("tunnel");
        assertEquals(Rarity.EPIC, rune.item().rarity());
        assertEquals(Set.of(Fit.SHOVEL), rune.fits());
        assertEquals(3, rune.maxRank().getAsInt());
    }

    @Test
    void shapesAre1x2_2x2_3x3() {
        assertEquals(1, TunnelShape.cells(1).size());
        assertEquals(3, TunnelShape.cells(2).size());
        assertEquals(8, TunnelShape.cells(3).size());
        assertEquals(1, TunnelShape.width(1));
        assertEquals(2, TunnelShape.height(1));
        assertEquals(2, TunnelShape.width(2));
        assertEquals(2, TunnelShape.height(2));
        assertEquals(3, TunnelShape.width(3));
        assertEquals(3, TunnelShape.height(3));
    }

    @Test
    void rank1DigsTheBlockAbove() {
        Block dug = world.getBlockAt(0, 10, 0);
        wall();
        assertEquals(
                List.of(world.getBlockAt(0, 11, 0)), TunnelListener.blocks(dug, BlockFace.SOUTH, BlockFace.NORTH, 1));
    }

    @Test
    void rank2IsTwoByTwoAboveAndToTheRight() {
        wall();
        Block dug = world.getBlockAt(0, 10, 0);
        // The player looks north, into a wall dug from its south face: right is east (+x).
        var blocks = TunnelListener.blocks(dug, BlockFace.SOUTH, BlockFace.NORTH, 2);
        assertEquals(3, blocks.size());
        assertTrue(blocks.contains(world.getBlockAt(0, 11, 0)));
        assertTrue(blocks.contains(world.getBlockAt(1, 10, 0)));
        assertTrue(blocks.contains(world.getBlockAt(1, 11, 0)));
    }

    @Test
    void rank3IsThreeByThreeAroundTheBlock() {
        wall();
        var blocks = TunnelListener.blocks(world.getBlockAt(0, 10, 0), BlockFace.SOUTH, BlockFace.NORTH, 3);
        assertEquals(8, blocks.size());
        assertTrue(blocks.stream().allMatch(b -> b.getZ() == 0));
        assertTrue(blocks.stream().allMatch(b -> Math.abs(b.getX()) <= 1 && Math.abs(b.getY() - 10) <= 1));
    }

    @Test
    void aFloorDugFromAboveIsASquareOnTheFloor() {
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                world.getBlockAt(x, 10, z).setType(Material.DIRT);
            }
        }
        var blocks = TunnelListener.blocks(world.getBlockAt(0, 10, 0), BlockFace.UP, BlockFace.NORTH, 3);
        assertEquals(8, blocks.size());
        assertTrue(blocks.stream().allMatch(b -> b.getY() == 10));
    }

    @Test
    void onlyShovelBlocksAreDug() {
        wall();
        world.getBlockAt(0, 11, 0).setType(Material.STONE);
        world.getBlockAt(1, 10, 0).setType(Material.BEDROCK);
        world.getBlockAt(-1, 10, 0).setType(Material.AIR);
        var blocks = TunnelListener.blocks(world.getBlockAt(0, 10, 0), BlockFace.SOUTH, BlockFace.NORTH, 3);
        assertEquals(5, blocks.size());
        assertFalse(blocks.contains(world.getBlockAt(0, 11, 0)));
        assertFalse(blocks.contains(world.getBlockAt(1, 10, 0)));
    }

    @Test
    void aToolBreakDigsTheTunnelAndSneakingDigsOneBlock() {
        wall();
        player.setSneaking(true);
        dig(world.getBlockAt(0, 10, 0), shovel(3), BreakCause.TOOL);
        assertEquals(0, broken.size());
        player.setSneaking(false);
        dig(world.getBlockAt(0, 10, 0), shovel(3), BreakCause.TOOL);
        assertEquals(8, broken.size());
    }

    @Test
    void onlyAToolBreakStartsATunnelAndAToolWithoutTheRuneDoesNothing() {
        wall();
        dig(world.getBlockAt(0, 10, 0), shovel(3), BreakCause.EFFECT);
        assertEquals(0, broken.size());
        ItemStack plain = items.create(
                items.register(RuneItem.tool(
                        "tunnel_plain", Rarity.EPIC, ToolKind.SHOVEL, "test_rune", ToolSpec.DEFAULT)),
                1);
        dig(world.getBlockAt(0, 10, 0), plain, BreakCause.TOOL);
        assertEquals(0, broken.size());
    }
}
