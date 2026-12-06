package com.alfgoto.rune.gameplay.excavation;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import java.util.function.Predicate;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffectType;

/**
 * Amber Shovel: while an unbroken tool with the {@link #POISON_IMMUNITY} Trait is in the main hand, Poison cannot
 * be applied, and Poison already on the player is removed (checked every 10 ticks).
 */
public final class PoisonImmunityListener implements Listener {

    /** The effect id of the poison immunity Trait binding. The binding value is 1 (on). */
    public static final String POISON_IMMUNITY = "poison_immunity";

    private final Plugin plugin;
    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final Predicate<ItemStack> isBroken;

    public PoisonImmunityListener(
            Plugin plugin, ItemRegistry items, ToolLoadout loadout, Predicate<ItemStack> isBroken) {
        this.plugin = plugin;
        this.items = items;
        this.loadout = loadout;
        this.isBroken = isBroken;
    }

    /** Starts the repeating check that removes Poison already on the player (shovel taken in hand after). */
    public void start() {
        plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            for (Player player : plugin.getServer().getOnlinePlayers()) {
                if (immune(player)) {
                    player.removePotionEffect(PotionEffectType.POISON);
                }
            }
        }, 10L, 10L);
    }

    boolean immune(Player player) {
        ItemStack tool = player.getInventory().getItemInMainHand();
        return tool != null
                && items.of(tool).isPresent()
                && !isBroken.test(tool)
                && loadout.total(tool, POISON_IMMUNITY) > 0;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPotion(EntityPotionEffectEvent event) {
        if (event.getEntity() instanceof Player player
                && event.getNewEffect() != null
                && event.getNewEffect().getType().equals(PotionEffectType.POISON)
                && immune(player)) {
            event.setCancelled(true);
        }
    }
}
