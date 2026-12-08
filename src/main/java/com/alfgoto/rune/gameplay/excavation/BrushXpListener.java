package com.alfgoto.rune.gameplay.excavation;

import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.plugin.Plugin;

/**
 * Archaeology: a player who brushes a natural suspicious sand or gravel block until it reveals its loot gets
 * Excavation XP once. Paper has no brush-complete event, so a right-click with a brush on a suspicious block is
 * remembered, and a short repeating check sees when that block has turned into plain sand or gravel (what the
 * game does when brushing ends). Breaking the block turns it into air: no XP. A block with any Block Tracking tag
 * (placed, fluid-made...) gives nothing. Nothing requires brushing: it is a small bonus.
 */
public final class BrushXpListener implements Listener {

    /** How long a brush start is remembered (ticks). Brushing a block takes about 2 seconds. */
    static final long WINDOW_TICKS = 200;

    private static final long CHECK_TICKS = 4;

    private record Pending(UUID player, Block block, Material before, long startedAt) {}

    private final Plugin plugin;
    private final BlockTracker tracker;
    private final JobProgress progress;
    private final Job job;
    private final double xp;
    private final Map<Block, Pending> pending = new HashMap<>();
    private long now;

    public BrushXpListener(Plugin plugin, BlockTracker tracker, JobProgress progress, Job job, double xp) {
        this.plugin = plugin;
        this.tracker = tracker;
        this.progress = progress;
        this.job = job;
        this.xp = xp;
    }

    /** Starts the repeating check. */
    public void start() {
        plugin.getServer().getScheduler().runTaskTimer(plugin, this::check, CHECK_TICKS, CHECK_TICKS);
    }

    static boolean isSuspicious(Material material) {
        return material == Material.SUSPICIOUS_SAND || material == Material.SUSPICIOUS_GRAVEL;
    }

    /** What a suspicious block turns into when its brushing is done. */
    static Material revealed(Material suspicious) {
        return suspicious == Material.SUSPICIOUS_SAND ? Material.SAND : Material.GRAVEL;
    }

    /** True when the block was revealed (not broken) and nothing marks it as player- or fluid-made. */
    static boolean pays(Material before, Material after, Set<?> tags) {
        return isSuspicious(before) && after == revealed(before) && tags.isEmpty();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null) {
            return;
        }
        Block block = event.getClickedBlock();
        if (!isSuspicious(block.getType())) {
            return;
        }
        EquipmentSlot hand = event.getHand();
        if (hand == null || event.getPlayer().getInventory().getItem(hand).getType() != Material.BRUSH) {
            return;
        }
        pending.put(block, new Pending(event.getPlayer().getUniqueId(), block, block.getType(), now));
    }

    void check() {
        now += CHECK_TICKS;
        Iterator<Pending> it = pending.values().iterator();
        while (it.hasNext()) {
            Pending entry = it.next();
            Material type = entry.block().getType();
            if (type == entry.before() && now - entry.startedAt() <= WINDOW_TICKS) {
                continue; // still being brushed
            }
            it.remove();
            if (pays(entry.before(), type, tracker.tags(entry.block()))) {
                progress.addJobXp(entry.player(), job, xp);
            }
        }
    }
}
