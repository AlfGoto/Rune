package com.alfgoto.rune.visuals.transmutation;

import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import java.util.random.RandomGenerator;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Right-clicking an enchanting table opens the Transmutation menu instead of the vanilla screen (vanilla enchanting
 * stays off, see {@code NoEnchantingListener}). Sneaking with an item in hand keeps placing blocks.
 */
final class TransmutationListener implements Listener {

    private final RuneRegistry runes;
    private final RandomGenerator random;

    TransmutationListener(RuneRegistry runes, RandomGenerator random) {
        this.runes = runes;
        this.random = random;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK
                || event.getHand() != EquipmentSlot.HAND
                || event.getClickedBlock() == null
                || event.getClickedBlock().getType() != Material.ENCHANTING_TABLE) {
            return;
        }
        Player player = event.getPlayer();
        if (player.isSneaking() && (hasItem(player.getInventory().getItemInMainHand())
                || hasItem(player.getInventory().getItemInOffHand()))) {
            return;
        }
        event.setUseInteractedBlock(Event.Result.DENY);
        event.setUseItemInHand(Event.Result.DENY);
        new TransmutationMenu(player, runes, random).open(player);
    }

    private static boolean hasItem(org.bukkit.inventory.ItemStack stack) {
        return stack != null && !stack.getType().isAir();
    }
}
