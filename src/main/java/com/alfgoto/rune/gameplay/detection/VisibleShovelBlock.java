package com.alfgoto.rune.gameplay.detection;

import java.util.Optional;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;

/**
 * Finds the shovel block a player is looking at (Dig Dash). One ray trace, no scan: the first block the look hits
 * is the nearest visible one.
 */
public final class VisibleShovelBlock {

    private VisibleShovelBlock() {}

    /** The shovel block the player looks at within {@code range} blocks of the eyes. Empty when they look at anything else. */
    public static Optional<Block> lookedAt(Player player, double range) {
        Location eye = player.getEyeLocation();
        RayTraceResult hit =
                player.getWorld().rayTraceBlocks(eye, eye.getDirection(), range, FluidCollisionMode.NEVER, true);
        if (hit == null || hit.getHitBlock() == null || !isShovelBlock(hit.getHitBlock())) {
            return Optional.empty();
        }
        return Optional.of(hit.getHitBlock());
    }

    /** A block a shovel mines: no air, fluids or unbreakable blocks (bedrock...). */
    public static boolean isShovelBlock(Block block) {
        return Tag.MINEABLE_SHOVEL.isTagged(block.getType()) && block.getType().getHardness() >= 0;
    }
}
