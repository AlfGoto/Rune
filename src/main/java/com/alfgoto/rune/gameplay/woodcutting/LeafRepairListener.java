package com.alfgoto.rune.gameplay.woodcutting;

import com.alfgoto.rune.gameplay.runes.Heartbeat;
import org.bukkit.Location;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;

/**
 * Elder Axe: while it is in the main hand and the player stands under leaves, it repairs itself, once a second.
 * "Under leaves" = a leaf block in the column above the player's head, within {@code reach} blocks, with nothing
 * solid (other than leaves) in between. A Broken axe does not repair: it is fixed at an anvil.
 */
final class LeafRepairListener {

    private final HeldAxe held;
    private final int reach;

    LeafRepairListener(HeldAxe held, int reach) {
        this.held = held;
        this.reach = reach;
    }

    /** Subscribes the check (every second). */
    void start(Heartbeat heartbeat) {
        heartbeat.every(20, (player, effects) -> tick(player));
    }

    private void tick(Player player) {
        int amount = (int) held.value(player, AxeTraits.LEAF_SELF_REPAIR);
        if (amount > 0 && underLeaves(player.getEyeLocation(), reach)) {
            ItemStack tool = player.getInventory().getItemInMainHand();
            if (tool.getItemMeta() instanceof Damageable meta && meta.hasDamage()) {
                repair(tool, amount);
                player.getInventory().setItemInMainHand(tool);
            }
        }
    }

    static boolean underLeaves(Location eye, int reach) {
        Block above = eye.getBlock();
        for (int i = 1; i <= reach; i++) {
            above = above.getRelative(0, 1, 0);
            if (Tag.LEAVES.isTagged(above.getType())) {
                return true;
            }
            if (above.getType().isSolid()) {
                return false;
            }
        }
        return false;
    }

    private static void repair(ItemStack tool, int amount) {
        tool.editMeta(Damageable.class, meta -> {
            if (meta.hasDamage()) {
                meta.setDamage(AxeTraits.repairedDamage(meta.getDamage(), amount));
            }
        });
    }
}
