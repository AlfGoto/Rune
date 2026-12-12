package com.alfgoto.rune.foundations.triggers;

import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import java.util.Set;

/**
 * How a broken block came to be, read once when the player breaks it (before Block Tracking clears its tags; a
 * two-block plant reads its lower half). {@code mayMultiply} is the one rule for every drop multiplier, Find and
 * Cache roll: the Job XP factor of the block is exactly 1 (natural, or a crop that grew naturally).
 */
public record BlockOrigin(Set<BlockTag> tags, boolean mayMultiply) {

    /** A natural block: what a break gets when nothing was snapshotted. */
    public static final BlockOrigin NATURAL = new BlockOrigin(Set.of(), true);

    public BlockOrigin {
        tags = Set.copyOf(tags);
    }
}
