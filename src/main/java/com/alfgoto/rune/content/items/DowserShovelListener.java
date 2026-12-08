package com.alfgoto.rune.content.items;

import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.gameplay.detection.OreRevealEvent;
import com.alfgoto.rune.gameplay.finds.FindChance;
import com.alfgoto.rune.gameplay.finds.FindDef;
import com.alfgoto.rune.gameplay.finds.FindRegistry;
import com.alfgoto.rune.gameplay.finds.FindRoll;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.bukkit.GameMode;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * Dowser's Shovel (docs/jobs/excavation.md): every {@code interval} seconds, natural blocks within the radius that
 * <b>will</b> drop a Find glow (Block Reveal, through {@link OreRevealEvent}). It peeks at the stable {@link FindRoll}
 * with the same chance the dig uses (no Area multiplier: the player breaks the block), so exactly the glowing blocks
 * drop a Find. Block Reveal removes the glow when the block is mined and never doubles it.
 */
public final class DowserShovelListener {

    /** The effect id of the Trait binding. Its value is the radius in blocks. */
    public static final String ID = "dowsing";

    /** The effect id of the scan interval in seconds. A tool without it scans every {@code intervalSeconds}. */
    public static final String INTERVAL_ID = "dowsing_interval";

    private final Plugin plugin;
    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final FindRegistry finds;
    private final FindChance findChance;
    private final BlockTracker tracker;
    private final Predicate<ItemStack> isBroken;
    private final int intervalSeconds;
    private final int glowSeconds;
    private long seconds;

    public DowserShovelListener(
            Plugin plugin,
            ItemRegistry items,
            ToolLoadout loadout,
            FindRegistry finds,
            FindChance findChance,
            BlockTracker tracker,
            Predicate<ItemStack> isBroken,
            int intervalSeconds,
            int glowSeconds) {
        this.plugin = plugin;
        this.items = items;
        this.loadout = loadout;
        this.finds = finds;
        this.findChance = findChance;
        this.tracker = tracker;
        this.isBroken = isBroken;
        this.intervalSeconds = Math.max(1, intervalSeconds);
        this.glowSeconds = Math.max(1, glowSeconds);
    }

    /** Starts the repeating scan. */
    public void start() {
        plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            tick();
            seconds++;
        }, 1L, 20L);
    }

    void tick() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            // A dig in creative drops no Find (FindDropListener) and spectators cannot dig: nothing may glow.
            GameMode mode = player.getGameMode();
            if (mode == GameMode.CREATIVE || mode == GameMode.SPECTATOR) {
                continue;
            }
            ItemStack tool = player.getInventory().getItemInMainHand();
            if (tool == null || items.of(tool).isEmpty() || isBroken.test(tool)) {
                continue;
            }
            int radius = (int) Math.floor(loadout.total(tool, ID));
            if (radius <= 0) {
                continue;
            }
            int interval = (int) Math.floor(loadout.total(tool, INTERVAL_ID));
            if (seconds % (interval > 0 ? interval : intervalSeconds) != 0) {
                continue;
            }
            List<Block> shown = scan(player, tool, radius);
            if (!shown.isEmpty()) {
                plugin.getServer().getPluginManager()
                        .callEvent(new OreRevealEvent(player, shown, glowSeconds * 20));
            }
        }
    }

    /** The natural blocks within {@code radius} of the player that drop a Find when the player digs them. */
    List<Block> scan(Player player, ItemStack tool, int radius) {
        World world = player.getWorld();
        Block center = player.getLocation().getBlock();
        double multiplier = findChance.multiplier(player, tool);
        boolean thundering = world.isThundering();
        double limit = (double) radius * radius;
        List<Block> result = new ArrayList<>();
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (!world.isChunkLoaded((center.getX() + x) >> 4, (center.getZ() + z) >> 4)) {
                    continue;
                }
                for (int y = -radius; y <= radius; y++) {
                    if (x * x + y * y + z * z > limit) {
                        continue;
                    }
                    Block block = center.getRelative(x, y, z);
                    if (dropsFind(block, multiplier, thundering)) {
                        result.add(block);
                    }
                }
            }
        }
        return result;
    }

    private boolean dropsFind(Block block, double multiplier, boolean thundering) {
        if (block.getType().isAir()) {
            return false;
        }
        List<FindDef> candidates = finds.candidates(block.getType(), block.getBiome().getKey().getKey(), block.getY());
        if (candidates.isEmpty() || tracker.has(block, BlockTag.PLACED) || tracker.has(block, BlockTag.FLUID)) {
            return false;
        }
        for (FindDef def : candidates) {
            if (def.thunderstorm() && !thundering) {
                continue;
            }
            double chance = FindRoll.chance(def.chance(), multiplier, 1);
            if (FindRoll.drops(block.getWorld().getUID(), block.getX(), block.getY(), block.getZ(), def.id(), chance)) {
                return true;
            }
        }
        return false;
    }
}
