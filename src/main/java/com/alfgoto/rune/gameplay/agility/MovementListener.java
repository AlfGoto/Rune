package com.alfgoto.rune.gameplay.agility;

import io.papermc.paper.event.entity.EntityKnockbackEvent;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

/** Tells the {@link MovementTracker} when a player is moved by something else than their own keys. */
final class MovementListener implements Listener {

    /** A player this close to a block a piston moves is taken as pushed by it (slime launchers included). */
    private static final double PISTON_REACH = 2;

    private final MovementTracker tracker;

    MovementListener(MovementTracker tracker) {
        this.tracker = tracker;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        tracker.interrupt(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onKnockback(EntityKnockbackEvent event) {
        if (event.getEntity() instanceof Player player) {
            tracker.push(player.getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onExtend(BlockPistonExtendEvent event) {
        piston(event.getBlock(), event.getDirection(), event.getBlocks());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onRetract(BlockPistonRetractEvent event) {
        piston(event.getBlock(), event.getDirection(), event.getBlocks());
    }

    private void piston(Block piston, BlockFace direction, List<Block> moved) {
        List<Block> blocks = new ArrayList<>(moved);
        blocks.add(piston.getRelative(direction)); // the piston head
        for (Block block : blocks) {
            var center = block.getLocation().add(0.5, 0.5, 0.5);
            for (Player player : block.getWorld().getNearbyPlayers(center, PISTON_REACH)) {
                tracker.push(player.getUniqueId());
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        tracker.forget(event.getPlayer().getUniqueId());
    }
}
