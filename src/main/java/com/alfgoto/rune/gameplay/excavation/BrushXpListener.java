package com.alfgoto.rune.gameplay.excavation;

import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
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

    private record Pending(UUID player, Block block, Material before, long startedAt, ItemStack brush) {}

    private final Plugin plugin;
    private final BlockTracker tracker;
    private final JobProgress progress;
    private final Job job;
    private final double xp;
    private final Map<Block, Pending> pending = new HashMap<>();

    public BrushXpListener(Plugin plugin, BlockTracker tracker, JobProgress progress, Job job, double xp) {
        this.plugin = plugin;
        this.tracker = tracker;
        this.progress = progress;
        this.job = job;
        this.xp = xp;
    }

    /** Subscribes the repeating check. */
    public void start(Heartbeat heartbeat) {
        heartbeat.every((int) CHECK_TICKS, (player, effects) -> check(player));
    }

    /** A player who leaves is checked a last time, then forgotten: no Heartbeat beat will reach them again. */
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        check(event.getPlayer());
        pending.values().removeIf(entry -> entry.player().equals(event.getPlayer().getUniqueId()));
    }

    static boolean isSuspicious(Material material) {
        return material == Material.SUSPICIOUS_SAND || material == Material.SUSPICIOUS_GRAVEL;
    }

    /** What a suspicious block turns into when its brushing is done. */
    static Material revealed(Material suspicious) {
        return suspicious == Material.SUSPICIOUS_SAND ? Material.SAND : Material.GRAVEL;
    }

    /** True when the block was revealed (not broken) and nothing marks it as player- or fluid-made. */
    static boolean pays(Material before, Material after, Set<BlockTag> tags) {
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
        if (hand == null) {
            return;
        }
        ItemStack brush = event.getPlayer().getInventory().getItem(hand);
        if (brush.getType() != Material.BRUSH) {
            return;
        }
        long now = plugin.getServer().getCurrentTick();
        pending.put(block, new Pending(event.getPlayer().getUniqueId(), block, block.getType(), now, brush.clone()));
    }

    void check(Player owner) {
        long now = plugin.getServer().getCurrentTick();
        Iterator<Pending> it = pending.values().iterator();
        while (it.hasNext()) {
            Pending entry = it.next();
            if (!entry.player().equals(owner.getUniqueId())) {
                continue;
            }
            Material type = entry.block().getType();
            if (type == entry.before() && now - entry.startedAt() <= WINDOW_TICKS) {
                continue; // still being brushed
            }
            it.remove();
            if (pays(entry.before(), type, tracker.tags(entry.block()))) {
                progress.addJobXp(entry.player(), job, xp);
                // Same event as a block break: the Cache roll and Excavation Quests hear it.
                Player player = Bukkit.getPlayer(entry.player());
                if (player != null) {
                    Bukkit.getPluginManager()
                            .callEvent(new JobActionEvent(player, job, xp, entry.block(), entry.brush()));
                }
            }
        }
    }
}
