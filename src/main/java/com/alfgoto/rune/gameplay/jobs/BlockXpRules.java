package com.alfgoto.rune.gameplay.jobs;

import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.blocktracking.FarmingCrops;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.CaveVines;
import org.bukkit.block.data.type.CaveVinesPlant;

/**
 * Anti-exploit rules for block Job XP (docs/design-decisions.md, "Anti-exploit"):
 * placed = 0, fluid-made = 0 (obsidian excepted), grown with bone meal = ×multiplier.
 * Blocks broken by TNT or creepers never reach here: they are not player breaks.
 */
public final class BlockXpRules {

    private final double bonemealMultiplier;

    public BlockXpRules(double bonemealMultiplier) {
        this.bonemealMultiplier = bonemealMultiplier;
    }

    /**
     * The one rule for drop multipliers, Finds and Cache rolls ({@code BlockOrigin.mayMultiply}): the XP factor is
     * exactly 1, so the block is natural, or a crop that grew naturally.
     */
    public boolean mayMultiply(BlockData data, Set<BlockTag> tags) {
        return multiplier(data, tags) == 1;
    }

    /**
     * Same as {@link #multiplier(Material, Set)}, plus the crop rule (the exception to {@code placed}): an age
     * crop counts at its last stage only; a torchflower or pitcher plant counts when it grew.
     * {@code tags} are those of the block that holds them.
     */
    public double multiplier(BlockData data, Set<BlockTag> tags) {
        Material material = data.getMaterial();
        if (FarmingCrops.BERRY_PLANTS.contains(material)) {
            return 0; // Berries count on right-click only: see harvestMultiplier
        }
        if (FarmingCrops.AGE_CROPS.contains(material)) {
            if (!(data instanceof Ageable ageable) || ageable.getAge() < ageable.getMaximumAge()) {
                return 0;
            }
            return tags.contains(BlockTag.GROWN_BONEMEAL) ? bonemealMultiplier : 1;
        }
        if (FarmingCrops.GROWN_PLANTS.contains(material)) {
            if (tags.contains(BlockTag.GROWN_BONEMEAL)) {
                return bonemealMultiplier;
            }
            return tags.contains(BlockTag.GROWN_NATURAL) ? 1 : 0;
        }
        return multiplier(material, tags);
    }

    /**
     * The factor of a broken block for a hoe: crops only, and a crop only at full growth (the Job XP crop rule).
     * Any other block gives 0. A two-block crop (pitcher plant) keeps its tags on the lower half.
     */
    public double cropMultiplier(Block block, BlockTracker tracker) {
        BlockData data = block.getBlockData();
        if (!FarmingCrops.isCrop(data.getMaterial())) {
            return 0;
        }
        Block tagged = data instanceof Bisected bisected && bisected.getHalf() == Bisected.Half.TOP
                ? block.getRelative(BlockFace.DOWN)
                : block;
        return multiplier(data, tracker.tags(tagged));
    }

    /**
     * The factor for a right-click Harvest of a berry plant (the exception to {@code placed}, like crops): a sweet
     * berry bush at its last stage, or a cave vine that has berries. Anything younger gives 0.
     */
    public double harvestMultiplier(BlockData data, Set<BlockTag> tags) {
        boolean grown = switch (data) {
            case Ageable ageable when data.getMaterial() == Material.SWEET_BERRY_BUSH ->
                    ageable.getAge() >= ageable.getMaximumAge();
            case CaveVines vines -> vines.isBerries();
            case CaveVinesPlant vines -> vines.isBerries(); // the lower part is a different data type
            default -> false;
        };
        if (!grown) {
            return 0;
        }
        return tags.contains(BlockTag.GROWN_BONEMEAL) ? bonemealMultiplier : 1;
    }

    /** The factor to apply to a block's base Job XP, given its tags. 0 means no XP. */
    public double multiplier(Material material, Set<BlockTag> tags) {
        if (tags.contains(BlockTag.PLACED)) {
            return 0;
        }
        if (tags.contains(BlockTag.FLUID) && material != Material.OBSIDIAN) {
            return 0;
        }
        if (tags.contains(BlockTag.GROWN_BONEMEAL)) {
            return bonemealMultiplier;
        }
        return 1;
    }
}
