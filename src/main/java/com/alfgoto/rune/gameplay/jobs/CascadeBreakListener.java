package com.alfgoto.rune.gameplay.jobs;

import com.alfgoto.rune.foundations.blocktracking.FarmingCrops;
import com.alfgoto.rune.foundations.triggers.BreakCause;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/**
 * Cascade breaks (docs/jobs/farming.md): breaking a sugar cane, cactus, bamboo or kelp block makes the blocks above
 * it fall. The player breaks each of them through {@link BlockBreaker}, so every one gives full XP, a Cache roll and
 * a Mastery count. Blocks that fall by a piston, water, TNT or a villager are not player breaks and give nothing.
 *
 * <p>The blocks are broken from the top down, so none of them has a block left above it: a cascade never starts
 * another one. Sneaking stops it (decision #310): the player breaks only the block they hit.
 * Effect breaks (Tunneler, Veinminer…) never start a cascade.
 */
public final class CascadeBreakListener implements Listener {

    public static final String EFFECT_ID = "cascade";

    private static final int MAX_HEIGHT = 384;

    private final BlockBreaker multiBreak;

    public CascadeBreakListener(BlockBreaker multiBreak) {
        this.multiBreak = multiBreak;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onBlockBreak(RuneBlockBreakEvent event) {
        Block broken = event.block();
        if (event.cause() == BreakCause.EFFECT
                || event.cause() == BreakCause.ALLAY
                || BlockBreaker.isSingleBlock(event.player())
                || !FarmingCrops.STACK_PLANTS.contains(broken.getType())) {
            return;
        }
        List<Block> falling = new ArrayList<>();
        Block above = broken.getRelative(BlockFace.UP);
        while (falling.size() < MAX_HEIGHT && FarmingCrops.fallsWith(broken.getType(), above.getType())) {
            falling.add(above);
            above = above.getRelative(BlockFace.UP);
        }
        if (falling.isEmpty()) {
            return;
        }
        EffectUsedEvent.fire(
                event.player(), EFFECT_ID, broken.getLocation().add(0.5, 0.5, 0.5), falling, falling.size());
        Collections.reverse(falling);
        multiBreak.breakAll(event.player(), falling, item -> true);
    }
}
