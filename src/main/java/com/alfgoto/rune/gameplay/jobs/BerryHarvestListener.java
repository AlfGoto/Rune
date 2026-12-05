package com.alfgoto.rune.gameplay.jobs;

import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import java.util.Optional;
import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerHarvestBlockEvent;

/**
 * Berries harvested by right-click: sweet berry bushes and cave vines (glow berries). One Harvest = Job XP once.
 * The bush goes back to an early stage after, so the next Harvest is the next regrow cycle.
 */
public final class BerryHarvestListener implements Listener {

    private final BlockActions actions;
    private final BlockXpRules rules;
    private final BlockTracker tracker;
    private final JobProgress progress;

    public BerryHarvestListener(
            BlockActions actions, BlockXpRules rules, BlockTracker tracker, JobProgress progress) {
        this.actions = actions;
        this.rules = rules;
        this.tracker = tracker;
        this.progress = progress;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHarvest(PlayerHarvestBlockEvent event) {
        Block block = event.getHarvestedBlock();
        Optional<BlockAction> action = actions.get(block.getType());
        if (action.isEmpty()) {
            return;
        }
        // The event fires before the block changes: its data is still the grown stage.
        double multiplier = rules.harvestMultiplier(block.getBlockData(), tracker.tags(block));
        double xp = action.get().xp() * multiplier;
        if (xp > 0) {
            // The plant regrows from scratch: a bone-meal tag must not carry over to the next cycle.
            // Only a Harvest that pays clears it: a 0 XP Harvest (age 2) keeps the tag.
            tracker.clear(block);
            progress.addJobXp(event.getPlayer().getUniqueId(), action.get().job(), xp);
            if (multiplier >= 1) { // Quests count natural harvests only
                Bukkit.getPluginManager().callEvent(new JobActionEvent(
                        event.getPlayer(),
                        action.get().job(),
                        xp,
                        block,
                        event.getPlayer().getInventory().getItemInMainHand()));
            }
        }
    }
}
