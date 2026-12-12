package com.alfgoto.rune.gameplay.finds;

import com.alfgoto.rune.foundations.triggers.BlockOrigin;
import com.alfgoto.rune.foundations.triggers.BreakCause;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.foundations.triggers.TreeFelled;
import java.util.function.Function;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.LeavesDecayEvent;

/**
 * Feeds the {@link FindEngine} from the four sources (docs/jobs/excavation.md, docs/rework-1.1.md D10 to D13): a
 * player's block break (a {@link FindSource#BLOCK} Find, a {@link FindSource#HARVEST} Find for a crop, a
 * {@link FindSource#LEAVES} Find for a leaf), a {@link TreeFelled} (once per tree) and a {@link LeavesDecayEvent}.
 * A Find gives no Cache roll.
 *
 * <p>It reads {@link RuneBlockBreakEvent#origin()}: the tags are read once, before Block Tracking clears them.
 */
public final class FindDropListener implements Listener {

    private final FindEngine engine;
    private final Function<Block, BlockOrigin> originOf;

    /** @param originOf how a block came to be, for blocks nobody broke (decaying leaves) */
    public FindDropListener(FindEngine engine, Function<Block, BlockOrigin> originOf) {
        this.engine = engine;
        this.originOf = originOf;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onBreak(RuneBlockBreakEvent event) {
        if (event.player().getGameMode() == GameMode.CREATIVE) {
            return; // creative breaks drop nothing
        }
        Block block = event.block();
        Material type = block.getType();
        boolean areaBreak = event.cause() == BreakCause.EFFECT || event.cause() == BreakCause.ALLAY;
        for (FindSource source : new FindSource[] {FindSource.BLOCK, FindSource.HARVEST, FindSource.LEAVES}) {
            engine.roll(source, block, type, event.origin(), event.player(), event.item(), areaBreak);
        }
    }

    /** Once per Felled Tree: rolled at the tree's base, with the type of its logs. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onTreeFelled(TreeFelled event) {
        if (event.player().getGameMode() == GameMode.CREATIVE || event.bases().isEmpty()) {
            return;
        }
        // TreeFelled only fires for a natural trunk: placed logs never count.
        engine.roll(
                FindSource.FELLED_TREE,
                event.bases().getFirst(),
                event.lastLog().getType(),
                BlockOrigin.NATURAL,
                event.player(),
                event.item(),
                false);
    }

    /**
     * Leaves that decay can drop a Find too. It runs before Block Tracking forgets the leaf (it clears at MONITOR).
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDecay(LeavesDecayEvent event) {
        Block block = event.getBlock();
        if (!Tag.LEAVES.isTagged(block.getType())) {
            return;
        }
        engine.roll(FindSource.LEAVES, block, block.getType(), originOf.apply(block), null, null, false);
    }
}
