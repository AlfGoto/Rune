package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.Levelled;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;

/**
 * Frost Walker (D46): plain Rune code, no enchantment on any item. While the player is on the ground, still water
 * around their feet turns into frosted ice (it melts on its own), like vanilla. Radius = base-radius + level.
 */
final class FrostWalkerListener implements Listener {

    private final ActiveEffects effects;
    private final int baseRadius;

    FrostWalkerListener(ActiveEffects effects, int baseRadius) {
        this.effects = effects;
        this.baseRadius = baseRadius;
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Location to = event.getTo();
        if (to == null || event.getFrom().getBlock().equals(to.getBlock())) {
            return;
        }
        Player player = event.getPlayer();
        if (!player.isOnGround() || player.isFlying()) {
            return;
        }
        int level = (int) Math.round(effects.total(player, FrostWalkerModule.ID));
        if (level <= 0) {
            return;
        }
        freezeAround(to, baseRadius + level);
    }

    /** Freezes the still water around {@code feet} (a player or a mount), {@code radius} blocks away at most. */
    static void freezeAround(Location feet, int radius) {
        Block center = feet.getBlock().getRelative(0, -1, 0);
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                // "+ 1" rounds the shape, like vanilla.
                if (dx * dx + dz * dz > radius * radius + 1) {
                    continue;
                }
                freeze(center.getRelative(dx, 0, dz));
            }
        }
    }

    private static void freeze(Block block) {
        if (block.getType() != Material.WATER
                || !(block.getBlockData() instanceof Levelled water)
                || water.getLevel() != 0
                || !block.getRelative(0, 1, 0).getType().isAir()) {
            return;
        }
        // Frosted ice starts at age 0, so it melts on its own.
        block.setType(Material.FROSTED_ICE, false);
    }
}
