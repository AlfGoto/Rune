package com.alfgoto.rune.foundations.blocktracking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.Piston;
import org.bukkit.event.block.BlockFormEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockSpreadEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class BlockTrackingTest {

    private World world;
    private BlockTracker tracker;
    private BlockTrackingListener listener;

    @BeforeEach
    void setUp() {
        ServerMock server = MockBukkit.mock();
        world = server.addSimpleWorld("w");
        tracker = new PdcBlockTracker("rune");
        listener = new BlockTrackingListener(tracker);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void addHasRemove() {
        Block block = world.getBlockAt(3, 64, -5);
        assertFalse(tracker.has(block, BlockTag.PLACED));
        tracker.add(block, BlockTag.PLACED);
        tracker.add(block, BlockTag.PLACED);
        assertTrue(tracker.has(block, BlockTag.PLACED));
        assertEquals(Set.of(BlockTag.PLACED), tracker.tags(block));
        assertFalse(tracker.has(world.getBlockAt(4, 64, -5), BlockTag.PLACED));
        tracker.remove(block, BlockTag.PLACED);
        assertFalse(tracker.has(block, BlockTag.PLACED));
        assertTrue(tracker.tags(block).isEmpty());
    }

    @Test
    void tagsLiveInChunkPdcSoTheySurviveRestart() {
        Block block = world.getBlockAt(3, 64, 5);
        tracker.add(block, BlockTag.PLACED);
        // The cache is written to the chunk data on save / stop; a fresh tracker then reads it, like after a restart.
        ((PdcBlockTracker) tracker).flush();
        assertTrue(new PdcBlockTracker("rune").has(block, BlockTag.PLACED));
    }

    @Test
    void tagsSurviveUnloadThenLoad() {
        PdcBlockTracker pdc = (PdcBlockTracker) tracker;
        Block block = world.getBlockAt(7, 70, 9);
        tracker.add(block, BlockTag.PLACED);
        tracker.add(block, BlockTag.FLUID);
        tracker.remove(block, BlockTag.FLUID);
        pdc.unload(block.getChunk());
        assertTrue(tracker.has(block, BlockTag.PLACED));
        assertFalse(tracker.has(block, BlockTag.FLUID));
        assertTrue(new PdcBlockTracker("rune").has(block, BlockTag.PLACED));
    }

    @Test
    void hasStaysFastWith50000TaggedBlocksInOneChunk() {
        // The mock world is 128 high: 2 tags x 32,768 positions = 65,536 entries in one chunk.
        for (int y = world.getMinHeight(); y < world.getMaxHeight(); y++) {
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    tracker.add(world.getBlockAt(x, y, z), BlockTag.PLACED);
                    tracker.add(world.getBlockAt(x, y, z), BlockTag.FLUID);
                }
            }
        }
        Block probe = world.getBlockAt(15, world.getMaxHeight() - 1, 15);
        long start = System.nanoTime();
        for (int i = 0; i < 100_000; i++) {
            assertTrue(tracker.has(probe, BlockTag.PLACED));
        }
        long ms = (System.nanoTime() - start) / 1_000_000;
        assertTrue(ms < 2_000, "100,000 has() calls took " + ms + " ms");
    }

    @Test
    void clearRemovesEveryTag() {
        Block block = world.getBlockAt(0, 10, 0);
        tracker.add(block, BlockTag.PLACED);
        tracker.clear(block);
        assertFalse(tracker.has(block, BlockTag.PLACED));
    }

    private Block piston(Material type, BlockFace facing) {
        Block piston = world.getBlockAt(0, 64, 0);
        piston.setType(type);
        Piston data = (Piston) piston.getBlockData();
        data.setFacing(facing);
        piston.setBlockData(data);
        return piston;
    }

    @Test
    void pistonExtendMovesTag() {
        Block piston = piston(Material.PISTON, BlockFace.EAST);
        Block pushed = world.getBlockAt(1, 64, 0);
        tracker.add(pushed, BlockTag.PLACED);
        listener.onPistonExtend(new BlockPistonExtendEvent(piston, List.of(pushed), BlockFace.EAST));
        assertFalse(tracker.has(pushed, BlockTag.PLACED));
        assertTrue(tracker.has(world.getBlockAt(2, 64, 0), BlockTag.PLACED));
    }

    @Test
    void pistonRetractMovesTagBack() {
        Block piston = piston(Material.STICKY_PISTON, BlockFace.EAST);
        Block pulled = world.getBlockAt(2, 64, 0);
        tracker.add(pulled, BlockTag.PLACED);
        listener.onPistonRetract(new BlockPistonRetractEvent(piston, List.of(pulled), BlockFace.EAST));
        assertFalse(tracker.has(pulled, BlockTag.PLACED));
        assertTrue(tracker.has(world.getBlockAt(1, 64, 0), BlockTag.PLACED));
    }

    @Test
    void debugToolIsCalledBlocksAndNeedsABlockInView() {
        var debug = new BlocksDebug(tracker);
        assertEquals("blocks", debug.name());
        var player = MockBukkit.getMock().addPlayer();
        debug.execute(player, List.of());
        assertEquals(
                "rune.block_tracking.debug.none",
                ((net.kyori.adventure.text.TranslatableComponent) player.nextComponentMessage()).key());
    }

    private static org.bukkit.block.BlockState state(Block block, Material type) {
        org.bukkit.block.BlockState state = block.getState();
        state.setType(type);
        return state;
    }

    @Test
    void naturalTreeGrowthGetsGrownNatural() {
        Block log = world.getBlockAt(0, 65, 0);
        tracker.add(log, BlockTag.PLACED); // a sapling the player planted
        listener.onStructureGrow(new org.bukkit.event.world.StructureGrowEvent(
                log.getLocation(), org.bukkit.TreeType.TREE, false, null, List.of(state(log, Material.OAK_LOG))));
        assertEquals(Set.of(BlockTag.GROWN_NATURAL), tracker.tags(log));
    }

    @Test
    void boneMealTreeGrowthGetsGrownBonemeal() {
        Block log = world.getBlockAt(0, 65, 0);
        listener.onStructureGrow(new org.bukkit.event.world.StructureGrowEvent(
                log.getLocation(), org.bukkit.TreeType.TREE, true, null, List.of(state(log, Material.OAK_LOG))));
        assertEquals(Set.of(BlockTag.GROWN_BONEMEAL), tracker.tags(log));
    }

    @Test
    void markBoostedTagsACropAndDropsStaleTags() {
        Block crop = world.getBlockAt(0, 65, 0);
        tracker.add(crop, BlockTag.PLACED);
        CropGrowth.markBoosted(tracker, crop);
        assertEquals(Set.of(BlockTag.GROWN_BONEMEAL), tracker.tags(crop));
        assertTrue(CropGrowth.isBoosted(tracker, crop));
    }

    @Test
    void breakingAGrownBlockClearsItsTag() {
        Block log = world.getBlockAt(0, 65, 0);
        tracker.add(log, BlockTag.GROWN_NATURAL);
        listener.onBreak(new org.bukkit.event.block.BlockBreakEvent(log, MockBukkit.getMock().addPlayer()));
        assertTrue(tracker.tags(log).isEmpty());
    }

    @Test
    void placingOverAStaleGrownTagLeavesOnlyPlaced() {
        Block block = world.getBlockAt(0, 65, 0);
        tracker.add(block, BlockTag.GROWN_NATURAL); // a leaf that decayed, tag never cleared
        var player = MockBukkit.getMock().addPlayer();
        listener.onPlace(new org.bukkit.event.block.BlockPlaceEvent(
                block,
                block.getState(),
                world.getBlockAt(0, 64, 0),
                new org.bukkit.inventory.ItemStack(Material.DIRT),
                player,
                true,
                org.bukkit.inventory.EquipmentSlot.HAND));
        assertEquals(Set.of(BlockTag.PLACED), tracker.tags(block));
    }

    private Set<BlockTag> placeWith(Block block, Material inHand) {
        var player = MockBukkit.getMock().addPlayer();
        listener.onPlace(new org.bukkit.event.block.BlockPlaceEvent(
                block,
                block.getState(),
                world.getBlockAt(0, 64, 0),
                new org.bukkit.inventory.ItemStack(inHand),
                player,
                true,
                org.bukkit.inventory.EquipmentSlot.HAND));
        return tracker.tags(block);
    }

    /** The listener only checks the entity type, so a bare proxy is enough. */
    private static org.bukkit.entity.FallingBlock fallingBlock() {
        return (org.bukkit.entity.FallingBlock) java.lang.reflect.Proxy.newProxyInstance(
                BlockTrackingTest.class.getClassLoader(),
                new Class<?>[] {org.bukkit.entity.FallingBlock.class},
                (proxy, method, args) -> null);
    }

    @Test
    void aLandedFallingBlockIsTaggedPlaced() {
        Block sand = world.getBlockAt(0, 65, 0);
        sand.setType(Material.SAND);
        var falling = fallingBlock();
        listener.onFallingBlock(new org.bukkit.event.entity.EntityChangeBlockEvent(
                falling, sand, Material.SAND.createBlockData()));
        assertEquals(Set.of(BlockTag.PLACED), tracker.tags(sand));
    }

    @Test
    void aFallingBlockLeavingItsSpotClearsTheTag() {
        Block sand = world.getBlockAt(0, 65, 0);
        tracker.add(sand, BlockTag.PLACED);
        var falling = fallingBlock();
        listener.onFallingBlock(new org.bukkit.event.entity.EntityChangeBlockEvent(
                falling, sand, Material.AIR.createBlockData()));
        assertTrue(tracker.tags(sand).isEmpty());
    }

    @Test
    void strippingANaturalLogKeepsItUntagged() {
        Block log = world.getBlockAt(0, 65, 0);
        log.setType(Material.STRIPPED_OAK_LOG);
        assertTrue(placeWith(log, Material.IRON_AXE).isEmpty());
    }

    @Test
    void strippingAPlacedLogKeepsPlaced() {
        Block log = world.getBlockAt(0, 65, 0);
        tracker.add(log, BlockTag.PLACED);
        assertEquals(Set.of(BlockTag.PLACED), placeWith(log, Material.IRON_AXE));
    }

    @Test
    void strippingABoneMealLogKeepsGrownBonemeal() {
        Block log = world.getBlockAt(0, 65, 0);
        tracker.add(log, BlockTag.GROWN_BONEMEAL);
        assertEquals(Set.of(BlockTag.GROWN_BONEMEAL), placeWith(log, Material.IRON_AXE));
    }

    @Test
    void placingARealBlockItemStillTagsPlaced() {
        Block log = world.getBlockAt(0, 65, 0);
        assertEquals(Set.of(BlockTag.PLACED), placeWith(log, Material.OAK_LOG));
    }

    @Test
    void plantingSeedsStillTagsPlaced() {
        Block crop = world.getBlockAt(0, 65, 0);
        assertEquals(Set.of(BlockTag.PLACED), placeWith(crop, Material.WHEAT_SEEDS));
    }

    private Block eastFacingDispenser() {
        Block dispenser = world.getBlockAt(0, 64, 0);
        dispenser.setType(Material.DISPENSER);
        var data = (org.bukkit.block.data.type.Dispenser) dispenser.getBlockData();
        data.setFacing(BlockFace.EAST);
        dispenser.setBlockData(data);
        return dispenser;
    }

    @Test
    void dispensedBlockItemIsTaggedPlaced() {
        Block dispenser = eastFacingDispenser();
        listener.onDispense(new org.bukkit.event.block.BlockDispenseEvent(
                dispenser, new org.bukkit.inventory.ItemStack(Material.STONE), new org.bukkit.util.Vector(1, 0, 0)));
        assertEquals(Set.of(BlockTag.PLACED), tracker.tags(world.getBlockAt(1, 64, 0)));
    }

    @Test
    void dispensedBlockItemIntoWaterIsTaggedPlaced() {
        Block dispenser = eastFacingDispenser();
        world.getBlockAt(1, 64, 0).setType(Material.WATER);
        listener.onDispense(new org.bukkit.event.block.BlockDispenseEvent(
                dispenser, new org.bukkit.inventory.ItemStack(Material.STONE), new org.bukkit.util.Vector(1, 0, 0)));
        assertEquals(Set.of(BlockTag.PLACED), tracker.tags(world.getBlockAt(1, 64, 0)));
    }

    @Test
    void dispensedNonBlockItemIsNotTagged() {
        Block dispenser = eastFacingDispenser();
        listener.onDispense(new org.bukkit.event.block.BlockDispenseEvent(
                dispenser, new org.bukkit.inventory.ItemStack(Material.ARROW), new org.bukkit.util.Vector(1, 0, 0)));
        assertTrue(tracker.tags(world.getBlockAt(1, 64, 0)).isEmpty());
    }

    @Test
    void fluidMadeBlocksAreTaggedFluid() {
        for (Material type : List.of(
                Material.COBBLESTONE,
                Material.COBBLED_DEEPSLATE,
                Material.STONE,
                Material.BASALT,
                Material.OBSIDIAN)) {
            Block block = world.getBlockAt(5, 64, 5);
            tracker.clear(block);
            block.setType(type);
            listener.onForm(new BlockFormEvent(block, block.getState()));
            assertTrue(tracker.has(block, BlockTag.FLUID), type.name());
        }
    }

    @Test
    void otherFormedBlocksAreNotTagged() {
        Block block = world.getBlockAt(6, 64, 5);
        block.setType(Material.SNOW);
        listener.onForm(new BlockFormEvent(block, block.getState()));
        assertTrue(tracker.tags(block).isEmpty());
    }

    @Test
    void spreadGrassIsNotTagged() {
        Block block = world.getBlockAt(7, 64, 5);
        block.setType(Material.GRASS_BLOCK);
        Block source = world.getBlockAt(8, 64, 5);
        listener.onSpread(new BlockSpreadEvent(block, source, block.getState()));
        assertTrue(tracker.tags(block).isEmpty());
    }

    @Test
    void pistonPushingARowKeepsEveryTag() {
        Block piston = piston(Material.PISTON, BlockFace.EAST);
        Block first = world.getBlockAt(1, 64, 0);
        Block second = world.getBlockAt(2, 64, 0);
        tracker.add(first, BlockTag.PLACED);
        tracker.add(second, BlockTag.PLACED);
        listener.onPistonExtend(new BlockPistonExtendEvent(piston, List.of(first, second), BlockFace.EAST));
        assertFalse(tracker.has(first, BlockTag.PLACED));
        assertTrue(tracker.has(second, BlockTag.PLACED));
        assertTrue(tracker.has(world.getBlockAt(3, 64, 0), BlockTag.PLACED));
    }
}
