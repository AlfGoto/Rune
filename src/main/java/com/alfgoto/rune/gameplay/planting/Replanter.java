package com.alfgoto.rune.gameplay.planting;

import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Replant, shared: take one matching item (seed, sapling, fungus) from a player's inventory and plant it. Used by
 * crop Replant and tree Replant (and later the Allay's Harvester and Forester). The item is taken only when the
 * block is really planted; with none in the inventory, nothing is planted. Creative players pay nothing. Planting
 * through {@code setBlockData} fires no block place event, so the new plant is natural growth, not a
 * player-placed block.
 */
public final class Replanter {

    private Replanter() {}

    /**
     * Plants {@code data} at {@code block} for {@code player}, paying one {@code item}.
     *
     * @return true when planted; false when the spot is taken, the plant cannot stand there, or the player has no
     *     {@code item}
     */
    public static boolean plant(Player player, Block block, BlockData data, Material item) {
        if (!canPlant(block, data)) {
            return false;
        }
        if (player.getGameMode() != GameMode.CREATIVE
                && !player.getInventory().removeItem(new ItemStack(item, 1)).isEmpty()) {
            return false;
        }
        block.setBlockData(data);
        return true;
    }

    /** True when the spot is free (air or replaceable) and {@code data} can stand there. */
    private static boolean canPlant(Block block, BlockData data) {
        return (block.getType().isAir() || block.isReplaceable()) && data.isSupported(block);
    }
}
