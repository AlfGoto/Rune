package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.triggers.BreakCause;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.foundations.triggers.Triggers;
import com.alfgoto.rune.gameplay.farming.AreaHarvest;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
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
import org.bukkit.block.data.Ageable;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Sweep and the shared area rules: the square per Rank, mature crops only, sneaking harvests one block. */
class SweepTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private World world;
    private ItemRegistry items;
    private RuneRegistry runes;
    private ToolLoadout loadout;
    private final List<Block> broken = new ArrayList<>();
    private int hoes;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        world = server.addSimpleWorld("sweep");
        items = plugin.context().get(ItemRegistry.class);
        runes = plugin.context().get(RuneRegistry.class);
        loadout = plugin.context().get(ToolLoadout.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private ItemStack hoe(int rank) {
        ItemStack hoe = items.create(
                items.register(RuneItem.tool(
                        "sweep_hoe_" + hoes++, Rarity.EPIC, ToolKind.HOE, "test_rune", ToolSpec.DEFAULT)),
                1);
        assertEquals(ToolLoadout.Result.INSTALLED, loadout.install(hoe, runes.get("sweep"), rank));
        return hoe;
    }

    private void crop(int x, int z, int age) {
        Block block = world.getBlockAt(x, 10, z);
        block.setType(Material.WHEAT);
        Ageable data = (Ageable) block.getBlockData();
        data.setAge(age);
        block.setBlockData(data);
    }

    /** A 9×9 field of wheat, all grown, around (0, 10, 0). */
    private void field() {
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                crop(x, z, 7);
            }
        }
    }

    private void harvest(Block block, ItemStack tool, BreakCause cause) {
        BlockBreaker multi = new BlockBreaker(plugin.context().get(Triggers.class), (p, b) -> {
            broken.add(b);
            b.setType(Material.AIR);
            return true;
        });
        SweepListener listener = new SweepListener(
                items, plugin.context().get(ActiveEffects.class), new AreaHarvest(multi), stack -> false);
        player.getInventory().setItemInMainHand(tool);
        listener.onBlockBreak(new RuneBlockBreakEvent(player, block, cause, tool));
    }

    @Test
    void theRuneIsEpicHoeOnlyWithFourRanks() {
        var rune = runes.get("sweep");
        assertEquals(Rarity.EPIC, rune.item().rarity());
        assertEquals(Set.of(Fit.HOE), rune.fits());
        assertEquals(4, rune.maxRank().getAsInt());
    }

    @Test
    void squareSizesAreRankPlusOne() {
        assertEquals(3, AreaHarvest.square(world.getBlockAt(0, 10, 0), BlockFace.NORTH, 2).size());
        assertEquals(8, AreaHarvest.square(world.getBlockAt(0, 10, 0), BlockFace.NORTH, 3).size());
        assertEquals(15, AreaHarvest.square(world.getBlockAt(0, 10, 0), BlockFace.NORTH, 4).size());
        assertEquals(24, AreaHarvest.square(world.getBlockAt(0, 10, 0), BlockFace.NORTH, 5).size());
    }

    @Test
    void oddSquaresAreCentredOnTheBrokenBlock() {
        var cells = AreaHarvest.square(world.getBlockAt(0, 10, 0), BlockFace.EAST, 5);
        assertTrue(cells.stream().allMatch(b -> Math.abs(b.getX()) <= 2 && Math.abs(b.getZ()) <= 2));
        assertTrue(cells.stream().allMatch(b -> b.getY() == 10));
    }

    @Test
    void evenSquaresExtendTowardWhereThePlayerFaces() {
        // Facing north (-z): forward is -z and right is +x.
        var two = AreaHarvest.square(world.getBlockAt(0, 10, 0), BlockFace.NORTH, 2);
        assertEquals(3, two.size());
        assertTrue(two.contains(world.getBlockAt(0, 10, -1)));
        assertTrue(two.contains(world.getBlockAt(1, 10, 0)));
        assertTrue(two.contains(world.getBlockAt(1, 10, -1)));
        // Facing south flips the square.
        var south = AreaHarvest.square(world.getBlockAt(0, 10, 0), BlockFace.SOUTH, 2);
        assertTrue(south.contains(world.getBlockAt(0, 10, 1)));
        assertTrue(south.contains(world.getBlockAt(-1, 10, 1)));
        // 4×4: four blocks forward, from one block left to two blocks right.
        var four = AreaHarvest.square(world.getBlockAt(0, 10, 0), BlockFace.NORTH, 4);
        assertTrue(four.stream().allMatch(b -> b.getZ() <= 0 && b.getZ() >= -3 && b.getX() >= -1 && b.getX() <= 2));
    }

    @Test
    void eachRankHarvestsItsSquareOfMatureCrops() {
        for (int rank = 1; rank <= 4; rank++) {
            broken.clear();
            field();
            player.getInventory().setItemInMainHand(new ItemStack(Material.AIR));
            harvest(world.getBlockAt(0, 10, 0), hoe(rank), BreakCause.TOOL);
            int side = rank + 1;
            assertEquals(side * side - 1, broken.size(), "rank " + rank);
        }
    }

    @Test
    void youngCropsStayAndAreNeverBroken() {
        field();
        crop(1, 0, 3);
        crop(-1, 0, 0);
        harvest(world.getBlockAt(0, 10, 0), hoe(2), BreakCause.TOOL);
        assertEquals(6, broken.size());
        assertFalse(broken.contains(world.getBlockAt(1, 10, 0)));
        assertFalse(broken.contains(world.getBlockAt(-1, 10, 0)));
        assertEquals(Material.WHEAT, world.getBlockAt(1, 10, 0).getType());
    }

    @Test
    void otherBlocksAreNotTouched() {
        field();
        world.getBlockAt(1, 10, 0).setType(Material.STONE);
        world.getBlockAt(-1, 10, 0).setType(Material.AIR);
        harvest(world.getBlockAt(0, 10, 0), hoe(2), BreakCause.TOOL);
        assertEquals(6, broken.size());
    }

    @Test
    void sneakingHarvestsOneBlock() {
        field();
        player.setSneaking(true);
        harvest(world.getBlockAt(0, 10, 0), hoe(4), BreakCause.TOOL);
        assertEquals(0, broken.size());
        player.setSneaking(false);
        harvest(world.getBlockAt(0, 10, 0), hoe(4), BreakCause.TOOL);
        assertEquals(24, broken.size());
    }

    @Test
    void aYoungBrokenCropStartsNoSweep() {
        field();
        crop(0, 0, 2);
        harvest(world.getBlockAt(0, 10, 0), hoe(4), BreakCause.TOOL);
        assertEquals(0, broken.size());
    }

    @Test
    void onlyAToolBreakStartsASweepAndAHoeWithoutTheRuneDoesNothing() {
        field();
        harvest(world.getBlockAt(0, 10, 0), hoe(4), BreakCause.EFFECT);
        assertEquals(0, broken.size());
        ItemStack plain = items.create(
                items.register(RuneItem.tool(
                        "sweep_plain", Rarity.EPIC, ToolKind.HOE, "test_rune", ToolSpec.DEFAULT)),
                1);
        harvest(world.getBlockAt(0, 10, 0), plain, BreakCause.TOOL);
        assertEquals(0, broken.size());
    }
}
