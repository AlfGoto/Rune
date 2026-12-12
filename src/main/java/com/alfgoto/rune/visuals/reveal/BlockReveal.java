package com.alfgoto.rune.visuals.reveal;

import com.alfgoto.rune.foundations.displays.PrivateDisplays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Color;
import org.bukkit.block.Block;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Outlines blocks through walls for one player, for a limited time.
 *
 * <p>Each block gets a glowing block display that only that player can see. The displays are not
 * saved with the world and are removed when the time is up, when the block is broken, when the
 * player leaves, and when the plugin is disabled. Ore Sense, Bone, Warden Pickaxe and
 * Worldheart use this.
 *
 * <p>A player has at most one display per block. Displays are indexed by block position, so
 * removing one block is a lookup, not a scan.
 */
public final class BlockReveal {

    private static final float SCALE = 1.002f;
    private static final float OFFSET = -(SCALE - 1f) / 2f;

    private final Plugin plugin;
    private final PrivateDisplays displays;
    /** Per player: block position -> its display. */
    private final Map<UUID, Map<BlockKey, Entry>> active = new HashMap<>();
    /** Blocks broken this tick, cleaned up together by one task (Veinminer breaks many at once). */
    private final Set<BlockKey> pending = new HashSet<>();

    public BlockReveal(Plugin plugin, PrivateDisplays displays) {
        this.plugin = plugin;
        this.displays = displays;
    }

    /**
     * Outlines the given blocks for one player.
     *
     * <p>A block the player already sees gets no second display: its end time is pushed back to the
     * latest one.
     *
     * @param ticks how long the outlines stay, in ticks (at least 1)
     * @param color outline colour
     */
    public void reveal(Player player, Collection<Block> blocks, int ticks, Color color) {
        if (blocks.isEmpty()) {
            return;
        }
        UUID playerId = player.getUniqueId();
        Map<BlockKey, Entry> shown = active.computeIfAbsent(playerId, id -> new HashMap<>());
        int length = Math.max(1, ticks);
        Reveal reveal = new Reveal(plugin.getServer().getCurrentTick() + length);
        for (Block block : blocks) {
            BlockKey key = BlockKey.of(block);
            Entry existing = shown.get(key);
            if (existing != null && existing.display.isRemoved()) {
                // Removed by the service (chunk unload): respawn it.
                release(existing.reveal, key);
                shown.remove(key);
                existing = null;
            }
            if (existing == null) {
                shown.put(key, new Entry(spawn(player, block, color), reveal));
                reveal.keys.add(key);
            } else if (existing.reveal.endTick < reveal.endTick) {
                release(existing.reveal, key);
                existing.reveal = reveal;
                reveal.keys.add(key);
            }
        }
        if (reveal.keys.isEmpty()) {
            if (shown.isEmpty()) {
                active.remove(playerId);
            }
            return;
        }
        reveal.task = plugin.getServer().getScheduler().runTaskLater(plugin, () -> end(playerId, reveal), length);
    }

    /**
     * Removes the outline of one block for every player who sees it, on the next tick. Breaks in the
     * same tick share one cleanup task.
     */
    public void forget(Block block) {
        if (active.isEmpty()) {
            return;
        }
        boolean first = pending.isEmpty();
        pending.add(BlockKey.of(block));
        if (first) {
            plugin.getServer().getScheduler().runTask(plugin, this::flushPending);
        }
    }

    /** Removes every outline of one player now. */
    public void clear(UUID playerId) {
        Map<BlockKey, Entry> shown = active.remove(playerId);
        if (shown != null) {
            removeAll(shown);
        }
    }

    /** Removes every outline of every player now. */
    public void clearAll() {
        active.values().forEach(BlockReveal::removeAll);
        active.clear();
        pending.clear();
    }

    /** Number of outlines currently shown to a player. */
    public int count(UUID playerId) {
        return active.getOrDefault(playerId, Map.of()).size();
    }

    private void flushPending() {
        List<BlockKey> keys = List.copyOf(pending);
        pending.clear();
        for (Iterator<Map<BlockKey, Entry>> players = active.values().iterator(); players.hasNext(); ) {
            Map<BlockKey, Entry> shown = players.next();
            for (BlockKey key : keys) {
                Entry entry = shown.remove(key);
                if (entry != null) {
                    entry.display.remove();
                    release(entry.reveal, key);
                }
            }
            if (shown.isEmpty()) {
                players.remove();
            }
        }
    }

    /** Takes a block out of a timer group; a group left empty is cancelled. */
    private static void release(Reveal reveal, BlockKey key) {
        reveal.keys.remove(key);
        if (reveal.keys.isEmpty() && reveal.task != null) {
            reveal.task.cancel();
        }
    }

    private void end(UUID playerId, Reveal reveal) {
        Map<BlockKey, Entry> shown = active.get(playerId);
        if (shown == null) {
            return;
        }
        for (BlockKey key : reveal.keys) {
            Entry entry = shown.remove(key);
            if (entry != null) {
                entry.display.remove();
            }
        }
        reveal.keys.clear();
        if (shown.isEmpty()) {
            active.remove(playerId);
        }
    }

    private static void removeAll(Map<BlockKey, Entry> shown) {
        for (Entry entry : shown.values()) {
            entry.display.remove();
            if (entry.reveal.task != null) {
                entry.reveal.task.cancel();
            }
        }
        shown.clear();
    }

    private PrivateDisplays.Handle spawn(Player player, Block block, Color color) {
        return displays.showBlock(player, block.getLocation(), block.getBlockData(), display -> {
            // The display sits inside a solid block (light 0), so force full light or the ore looks black.
            display.setBrightness(new Display.Brightness(15, 15));
            display.setGlowing(true);
            display.setGlowColorOverride(color);
            display.setTransformation(new Transformation(
                    new Vector3f(OFFSET, OFFSET, OFFSET),
                    new Quaternionf(),
                    new Vector3f(SCALE, SCALE, SCALE),
                    new Quaternionf()));
        });
    }

    /** Position of a block, usable as a map key. */
    private record BlockKey(UUID world, int x, int y, int z) {
        private static BlockKey of(Block block) {
            return new BlockKey(block.getWorld().getUID(), block.getX(), block.getY(), block.getZ());
        }
    }

    /** One display and the timer group it ends with. */
    private static final class Entry {
        private final PrivateDisplays.Handle display;
        private Reveal reveal;

        private Entry(PrivateDisplays.Handle display, Reveal reveal) {
            this.display = display;
            this.reveal = reveal;
        }
    }

    /** Blocks that end together, with one timer. */
    private static final class Reveal {
        private final long endTick;
        private final Set<BlockKey> keys = new HashSet<>();
        private BukkitTask task;

        private Reveal(long endTick) {
            this.endTick = endTick;
        }
    }
}
