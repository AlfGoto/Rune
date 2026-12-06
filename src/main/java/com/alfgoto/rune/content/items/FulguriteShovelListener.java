package com.alfgoto.rune.content.items;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import java.util.function.Predicate;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Fulgurite Shovel: while it is in the main hand (and not Broken), lightning does no damage to the player and
 * does not set them on fire.
 */
final class FulguriteShovelListener implements Listener {

    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final Predicate<ItemStack> isBroken;

    FulguriteShovelListener(ItemRegistry items, ToolLoadout loadout, Predicate<ItemStack> isBroken) {
        this.items = items;
        this.loadout = loadout;
        this.isBroken = isBroken;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (event.getCause() == EntityDamageEvent.DamageCause.LIGHTNING
                && event.getEntity() instanceof Player player
                && immune(player.getInventory().getItemInMainHand())) {
            event.setCancelled(true);
            player.setFireTicks(0);
        }
    }

    private boolean immune(ItemStack tool) {
        return tool != null
                && !tool.getType().isAir()
                && items.of(tool).isPresent()
                && !isBroken.test(tool)
                && loadout.total(tool, FulguriteShovelModule.LIGHTNING_IMMUNITY) > 0;
    }
}
