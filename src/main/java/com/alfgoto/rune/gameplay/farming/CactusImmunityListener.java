package com.alfgoto.rune.gameplay.farming;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import java.util.function.Predicate;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByBlockEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Desert Hoe: while an unbroken tool with the {@link #CACTUS_IMMUNITY} Trait is in the main hand, cacti do no
 * damage to the player.
 */
public final class CactusImmunityListener implements Listener {

    /** The effect id of the cactus immunity Trait binding. The binding value is 1 (on). */
    public static final String CACTUS_IMMUNITY = "cactus_immunity";

    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final Predicate<ItemStack> isBroken;

    public CactusImmunityListener(ItemRegistry items, ToolLoadout loadout, Predicate<ItemStack> isBroken) {
        this.items = items;
        this.loadout = loadout;
        this.isBroken = isBroken;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByBlockEvent event) {
        if (event.getCause() == EntityDamageEvent.DamageCause.CONTACT
                && event.getEntity() instanceof Player player
                && event.getDamager() != null
                && event.getDamager().getType() == Material.CACTUS
                && immune(player.getInventory().getItemInMainHand())) {
            event.setCancelled(true);
        }
    }

    public boolean immune(ItemStack tool) {
        return tool != null
                && !tool.getType().isAir()
                && items.of(tool).isPresent()
                && !isBroken.test(tool)
                && loadout.total(tool, CACTUS_IMMUNITY) > 0;
    }
}
