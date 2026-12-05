package com.alfgoto.rune.foundations.blocktracking;

import org.bukkit.block.Block;

/**
 * The shared rule for crops pushed to growth by force (bone meal, Bloom, Verdant Heart, any instant growth).
 * A boosted crop is tagged {@link BlockTag#GROWN_BONEMEAL}: its Harvest gives x{@code jobs.bonemeal-multiplier}
 * XP (and Mastery once a hoe Mastery exists), and it never counts for Quests. Every such effect calls this one helper.
 */
public final class CropGrowth {

    private CropGrowth() {}

    /** Tag a crop as pushed by force. Drops any stale tag first (a planted tag, say). */
    public static void markBoosted(BlockTracker tracker, Block block) {
        tracker.clear(block);
        tracker.add(block, BlockTag.GROWN_BONEMEAL);
    }

    /** True when the crop was pushed by force. */
    public static boolean isBoosted(BlockTracker tracker, Block block) {
        return tracker.has(block, BlockTag.GROWN_BONEMEAL);
    }
}
