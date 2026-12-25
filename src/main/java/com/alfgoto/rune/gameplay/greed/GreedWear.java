package com.alfgoto.rune.gameplay.greed;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;

/**
 * The price of Greed: the item wears out faster. It runs after Unbreaking (that listener is HIGH, this one HIGHEST),
 * so Unbreaking spares first and Greed multiplies what is left. The Broken check is also HIGHEST, so the order with
 * it is not fixed: Greed never takes the last durability itself (it stops one point short), and the Broken check
 * catches the hit after.
 */
public final class GreedWear implements Listener {

    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final GreedRules rules;

    public GreedWear(ItemRegistry items, ToolLoadout loadout, GreedRules rules) {
        this.items = items;
        this.loadout = loadout;
        this.rules = rules;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onItemDamage(PlayerItemDamageEvent event) {
        ItemStack item = event.getItem();
        if (items.of(item).isEmpty()) {
            return;
        }
        int rank = (int) Math.round(Stacking.total(GreedRules.ID, loadout.sources(item, event.getPlayer())));
        if (rank > 0) {
            int damage = rules.wear(event.getDamage(), rank);
            // The Broken check (also HIGHEST) may run before or after this listener. Never take the last durability
            // here: stop one point short, so the tool is never destroyed and the next hit goes to the Broken state.
            if (item.getItemMeta() instanceof Damageable meta && meta.hasMaxDamage()) {
                int left = meta.getMaxDamage() - meta.getDamage();
                if (event.getDamage() < left && damage >= left) {
                    damage = left - 1;
                }
            }
            event.setDamage(damage);
        }
    }
}
