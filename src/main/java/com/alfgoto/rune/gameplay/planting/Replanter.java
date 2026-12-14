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

    /** Takes one {@code item} from the inventory up front (creative: free). False when the player has none. */
    public static boolean take(Player player, Material item) {
        return player.getGameMode() == GameMode.CREATIVE
                || player.getInventory().removeItem(new ItemStack(item, 1)).isEmpty();
    }

    /** Gives back an item paid with {@link #take}: into the inventory, else at the feet. Creative: nothing. */
    public static void refund(Player player, Material item) {
        if (player.getGameMode() == GameMode.CREATIVE) {
            return;
        }
        player.getInventory()
                .addItem(new ItemStack(item, 1))
                .values()
                .forEach(rest -> player.getWorld().dropItem(player.getLocation(), rest));
    }

    /** Plants {@code data} at {@code block} when the spot is free; the item was already paid with {@link #take}. */
    public static boolean plantPaid(Block block, BlockData data) {
        if (!canPlant(block, data)) {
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
