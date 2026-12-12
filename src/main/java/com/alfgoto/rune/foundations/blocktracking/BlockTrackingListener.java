package com.alfgoto.rune.foundations.blocktracking;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.Directional;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.Snowman;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.LeavesDecayEvent;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.block.BlockFertilizeEvent;
import org.bukkit.event.block.BlockFormEvent;
import org.bukkit.event.block.BlockGrowEvent;
import org.bukkit.event.block.BlockMultiPlaceEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BlockSpreadEvent;
import org.bukkit.event.block.EntityBlockFormEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.world.StructureGrowEvent;

/**
 * Feeds a {@link BlockTracker} from Paper events: tag on place, tag grown blocks, clear on break, move with
 * pistons.
 */
public final class BlockTrackingListener implements Listener {

    private static final Set<Material> FLUID_MADE = Set.of(
            Material.COBBLESTONE,
            Material.COBBLED_DEEPSLATE,
            Material.STONE,
            Material.BASALT,
            Material.OBSIDIAN);

    /** Plants that spread or grow one block at a time (other growths come as a structure). */
    private static final Set<Material> SPREADING = Set.of(
            Material.VINE,
            Material.GLOW_LICHEN,
            Material.BIG_DRIPLEAF,
            Material.BIG_DRIPLEAF_STEM,
            Material.CHORUS_PLANT,
            Material.CHORUS_FLOWER,
            Material.TORCHFLOWER,
            Material.PITCHER_PLANT,
            Material.BROWN_MUSHROOM,
            Material.RED_MUSHROOM,
            Material.SEA_PICKLE);

    private final BlockTracker tracker;

    public BlockTrackingListener(BlockTracker tracker) {
        this.tracker = tracker;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        // A tool that changes a block (axe strips, hoe tills, shovel paths, wax) fires a place event.
        // The block is transformed, not placed: its tags stay as they were. Seeds and other plant items
        // are not tools: planting them is a real place and keeps the `placed` tag.
        if (changesBlocks(event.getItemInHand().getType())) {
            return;
        }
        if (event instanceof BlockMultiPlaceEvent multi) {
            for (BlockState state : multi.getReplacedBlockStates()) {
                markPlaced(state.getBlock());
            }
        }
        markPlaced(event.getBlockPlaced());
    }

    private static boolean changesBlocks(Material item) {
        String name = item.name();
        return name.endsWith("_AXE")
                || name.endsWith("_HOE")
                || name.endsWith("_SHOVEL")
                || item == Material.HONEYCOMB;
    }

    /**
     * A dispenser places a block without a place event. The block in front of it is tagged {@code placed}, so the
     * dispense - break - refill loop gives no Job XP. Only block items, only into a tile that is not solid
     * (air, water, replaceable plants), because a solid block cannot be replaced.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDispense(BlockDispenseEvent event) {
        if (!event.getItem().getType().isBlock()
                || !(event.getBlock().getBlockData() instanceof Directional directional)) {
            return;
        }
        Block target = event.getBlock().getRelative(directional.getFacing());
        if (!target.getType().isSolid()) {
            markPlaced(target);
        }
    }

    /** A placed block is not grown: drop any stale tag left at this spot first. */
    private void markPlaced(Block block) {
        tracker.clear(block);
        tracker.add(block, BlockTag.PLACED);
    }

    /** Trees, giant mushrooms, huge fungi, mangrove propagules. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onStructureGrow(StructureGrowEvent event) {
        BlockTag tag = event.isFromBonemeal() ? BlockTag.GROWN_BONEMEAL : BlockTag.GROWN_NATURAL;
        for (BlockState state : event.getBlocks()) {
            if (!state.getType().isAir()) {
                markGrown(state.getBlock(), tag);
            }
        }
    }

    /** Bone meal on glow lichen, big dripleaf and Farming crops. Other bone meal results are ignored. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFertilize(BlockFertilizeEvent event) {
        for (BlockState state : event.getBlocks()) {
            if (FarmingCrops.growsWithBonemeal(state.getType())) {
                CropGrowth.markBoosted(tracker, state.getBlock());
            } else if (SPREADING.contains(state.getType())) {
                markGrown(state.getBlock(), BlockTag.GROWN_BONEMEAL);
            }
        }
    }

    /** Vines and glow lichen spreading over time. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSpread(BlockSpreadEvent event) {
        if (SPREADING.contains(event.getNewState().getType())) {
            markGrown(event.getBlock(), BlockTag.GROWN_NATURAL);
        }
    }

    /** Chorus plants and flowers, stem fruits, cane, cactus, bamboo and kelp growing over time. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGrow(BlockGrowEvent event) {
        Material grown = event.getNewState().getType();
        // A planted bamboo sapling turns into bamboo: that base block was placed, it did not grow.
        if (grown == Material.BAMBOO && event.getBlock().getType() == Material.BAMBOO_SAPLING) {
            return;
        }
        if (SPREADING.contains(grown) || FarmingCrops.growsOneBlock(grown)) {
            markGrown(event.getBlock(), BlockTag.GROWN_NATURAL);
        }
    }

    /** A growth replaces what was there, so old tags (a planted sapling, say) must go. */
    private void markGrown(Block block, BlockTag tag) {
        tracker.clear(block);
        tracker.add(block, tag);
    }

    /** Fluids turning into a block: cobblestone / cobbled deepslate / stone / basalt generators, and obsidian. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onForm(BlockFormEvent event) {
        if (FLUID_MADE.contains(event.getNewState().getType())) {
            tracker.add(event.getBlock(), BlockTag.FLUID);
        }
    }

    /** A snow golem's trail is not snowfall: tagged {@code placed}, so it gives no Job XP. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGolemTrail(EntityBlockFormEvent event) {
        if (event.getEntity() instanceof Snowman) {
            markPlaced(event.getBlock());
        }
    }

    /**
     * Sand, gravel and other falling blocks: the block turns into an entity (tag cleared), then lands as a new
     * block. The landed block is tagged {@code placed}, so placing sand and breaking it again gives no Job XP.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFallingBlock(EntityChangeBlockEvent event) {
        if (!(event.getEntity() instanceof FallingBlock)) {
            return;
        }
        if (event.getTo().isAir()) {
            tracker.clear(event.getBlock());
        } else {
            markPlaced(event.getBlock());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        tracker.clear(event.getBlock());
    }

    /** Leaves that decay are gone: forget their tags (the Find engine reads them first, at HIGHEST). */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLeavesDecay(LeavesDecayEvent event) {
        tracker.clear(event.getBlock());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        move(event.getBlocks(), facing(event.getBlock()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        move(event.getBlocks(), facing(event.getBlock()).getOppositeFace());
    }

    private static BlockFace facing(Block piston) {
        return piston.getBlockData() instanceof Directional directional ? directional.getFacing() : BlockFace.UP;
    }

    /** Two phases, so blocks pushed into each other's old spot keep the right tags. */
    private void move(List<Block> blocks, BlockFace direction) {
        List<Set<BlockTag>> before = new ArrayList<>(blocks.size());
        for (Block block : blocks) {
            before.add(tracker.tags(block));
            tracker.clear(block);
        }
        for (int i = 0; i < blocks.size(); i++) {
            Block target = blocks.get(i).getRelative(direction);
            for (BlockTag tag : before.get(i)) {
                tracker.add(target, tag);
            }
        }
    }
}
