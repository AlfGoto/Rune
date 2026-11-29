package com.alfgoto.rune.gameplay.detection;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.LongSupplier;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Remembers which ores each player currently sees outlined (every {@link OreRevealEvent}), until the outline ends.
 * The Worldheart's click ({@link OrePull}) reads it. Only positions are kept, so a block that is no longer an ore
 * is simply skipped by the reader.
 */
public final class RevealedOres implements Listener {

    private record Pos(UUID world, int x, int y, int z) {}

    private final LongSupplier clock;
    /** Per player: ore position -> the tick its outline ends. */
    private final Map<UUID, Map<Pos, Long>> seen = new HashMap<>();

    /** {@code clock} gives the server tick. */
    public RevealedOres(LongSupplier clock) {
        this.clock = clock;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onReveal(OreRevealEvent event) {
        long now = clock.getAsLong();
        Map<Pos, Long> mine = seen.computeIfAbsent(event.player().getUniqueId(), id -> new HashMap<>());
        mine.values().removeIf(end -> end <= now);
        long end = now + Math.max(1, event.ticks());
        for (Block ore : event.ores()) {
            Pos pos = new Pos(ore.getWorld().getUID(), ore.getX(), ore.getY(), ore.getZ());
            mine.merge(pos, end, Math::max);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        seen.remove(event.getPlayer().getUniqueId());
    }

    /** The outlined ores of {@code player} within {@code radius} blocks of them, nearest first. */
    public List<Block> within(Player player, double radius) {
        Map<Pos, Long> mine = seen.get(player.getUniqueId());
        if (mine == null) {
            return List.of();
        }
        long now = clock.getAsLong();
        mine.values().removeIf(end -> end <= now);
        World world = player.getWorld();
        Location at = player.getLocation();
        double limit = radius * radius;
        List<Block> found = new ArrayList<>();
        for (Pos pos : mine.keySet()) {
            if (!pos.world().equals(world.getUID())) {
                continue;
            }
            double dx = pos.x() + 0.5 - at.getX();
            double dy = pos.y() + 0.5 - at.getY();
            double dz = pos.z() + 0.5 - at.getZ();
            if (dx * dx + dy * dy + dz * dz <= limit) {
                found.add(world.getBlockAt(pos.x(), pos.y(), pos.z()));
            }
        }
        found.sort((a, b) -> Double.compare(distance(a, at), distance(b, at)));
        return found;
    }

    private static double distance(Block block, Location at) {
        return block.getLocation().add(0.5, 0.5, 0.5).distanceSquared(at);
    }
}
