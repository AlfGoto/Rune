package com.alfgoto.rune.gameplay.jobs;

import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.foundations.blocktracking.FarmingCrops;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.BlockData;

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
     * Same as {@link #multiplier(Material, Set)}, plus the crop rule (the exception to {@code placed}): an age
     * crop counts at its last stage only; a torchflower or pitcher plant counts when it grew.
     * {@code tags} are those of the block that holds them.
     */
    public double multiplier(BlockData data, Set<BlockTag> tags) {
        Material material = data.getMaterial();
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
