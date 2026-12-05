package com.alfgoto.rune.gameplay.jobs;

import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.customblocks.CustomBlock;
import com.alfgoto.rune.foundations.customblocks.CustomBlocks;
import com.alfgoto.rune.text.Text;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import java.util.Optional;
import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Bisected;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/**
 * Turns a player's block break into Job XP: looks the block up in {@link BlockActions}, applies
 * {@link BlockXpRules}, and grants the result through {@link JobProgress}.
 *
 * <p>Block Tracking clears a block's tags when it breaks, so this must run before that.
 * {@code BlockTrackingModule} depends on {@code TriggersModule} to keep that order.
 */
public final class BlockActionListener implements Listener {

    private final BlockActions actions;
    private final BlockXpRules rules;
    private final BlockTracker tracker;
    private final JobProgress progress;
    private final CustomBlocks customBlocks;

    public BlockActionListener(
            BlockActions actions, BlockXpRules rules, BlockTracker tracker, JobProgress progress) {
        this(actions, rules, tracker, progress, new CustomBlocks(Text.NAMESPACE));
    }

    public BlockActionListener(
            BlockActions actions,
            BlockXpRules rules,
            BlockTracker tracker,
            JobProgress progress,
            CustomBlocks customBlocks) {
        this.actions = actions;
        this.rules = rules;
        this.tracker = tracker;
        this.progress = progress;
        this.customBlocks = customBlocks;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onBlockBreak(RuneBlockBreakEvent event) {
        Block block = event.block();
        // A Custom Block has its own entry and never uses its disguise's (ADR 0006).
        Optional<CustomBlock> custom = customBlocks.at(block);
        Optional<BlockAction> action = custom.isPresent()
                ? actions.getCustom(custom.get().id())
                : actions.get(block.getType());
        if (action.isEmpty()) {
            return;
        }
        // A two-block block (pitcher plant, door) keeps its tags on the lower half.
        // Read the lower half's tags for a top half.
        Block tagged = block.getBlockData() instanceof Bisected bisected && bisected.getHalf() == Bisected.Half.TOP
                ? block.getRelative(BlockFace.DOWN)
                : block;
        double multiplier = rules.multiplier(block.getBlockData(), tracker.tags(tagged));
        double xp = action.get().xp() * multiplier;
        if (xp > 0) {
            progress.addJobXp(event.player().getUniqueId(), action.get().job(), xp);
            if (multiplier >= 1) { // Quests count natural blocks only (no bone-meal growth loops)
                Bukkit.getPluginManager().callEvent(new JobActionEvent(
                        event.player(), action.get().job(), xp, block, event.item()));
            }
        }
    }
}
