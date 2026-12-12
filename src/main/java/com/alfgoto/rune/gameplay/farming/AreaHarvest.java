package com.alfgoto.rune.gameplay.farming;

import com.alfgoto.rune.foundations.blocktracking.FarmingCrops;
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The shared area rules of the Farming effects (docs/jobs/farming.md): Sweep, and later Scythe, Harvest Wave, Harvest
 * Moon and Eden all harvest through this helper.
 * <ul>
 *   <li>Only <b>mature</b> crops are harvested. A young crop is never touched, so it is never trampled.</li>
 *   <li>Every block goes through {@link BlockBreaker}: full Job XP, a Cache roll, a Mastery count and tool wear.</li>
 *   <li>Replant is not done here: each break fires the normal break event, so a hoe with Replant replants every
 *       crop it harvests (see {@code CropReplantListener}).</li>
 *   <li>Sneaking harvests one block ({@link BlockBreaker#isSingleBlock}).</li>
 * </ul>
 */
public final class AreaHarvest {

    private final BlockBreaker multiBreak;

    public AreaHarvest(BlockBreaker multiBreak) {
        this.multiBreak = multiBreak;
    }

    /** True for an age crop at its last growth stage. Berry bushes are right-click Harvests, never broken here. */
    public static boolean isMature(Block block) {
        Material type = block.getType();
        return FarmingCrops.AGE_CROPS.contains(type)
                && type != Material.SWEET_BERRY_BUSH
                && block.getBlockData() instanceof Ageable ageable
                && ageable.getAge() >= ageable.getMaximumAge();
    }

    /** The mature crops among the blocks, in the same order. */
    private static List<Block> matureOnly(Collection<Block> blocks) {
        List<Block> mature = new ArrayList<>();
        for (Block block : blocks) {
            if (isMature(block)) {
                mature.add(block);
            }
        }
        return mature;
    }

    /**
     * Harvests the mature crops among the blocks for the player. Does nothing while the player sneaks. Stops when
     * the main-hand item is no longer usable.
     */
    public void harvest(Player player, Collection<Block> blocks, Predicate<ItemStack> usable) {
        if (BlockBreaker.isSingleBlock(player)) {
            return;
        }
        List<Block> mature = matureOnly(blocks);
        if (!mature.isEmpty()) {
            multiBreak.breakAll(player, mature, usable);
        }
    }

    /**
     * The square of blocks around {@code origin} (same height) for a hoe sweep of the given side, without the origin
     * itself. An odd side (3, 5) is centred on the origin. An even side (2, 4) is anchored on the origin and extends
     * toward {@code facing} (the player's horizontal direction): forward {@code size - 1} blocks, and sideways from
     * {@code size / 2 - 1} blocks to the left to {@code size / 2} blocks to the right.
     */
    public static List<Block> square(Block origin, BlockFace facing, int size) {
        int fx = facing.getModX();
        int fz = facing.getModZ();
        if (fx == 0 && fz == 0) {
            fz = 1;
        }
        // Right of the player: facing north (0, -1) gives east (+1, 0).
        int rx = -fz;
        int rz = fx;
        boolean odd = size % 2 == 1;
        int forwardFrom = odd ? -(size / 2) : 0;
        int forwardTo = odd ? size / 2 : size - 1;
        int sideFrom = odd ? -(size / 2) : -(size / 2 - 1);
        int sideTo = size / 2;
        List<Block> cells = new ArrayList<>();
        for (int forward = forwardFrom; forward <= forwardTo; forward++) {
            for (int side = sideFrom; side <= sideTo; side++) {
                if (forward != 0 || side != 0) {
                    cells.add(origin.getRelative(fx * forward + rx * side, 0, fz * forward + rz * side));
                }
            }
        }
        return cells;
    }
}
