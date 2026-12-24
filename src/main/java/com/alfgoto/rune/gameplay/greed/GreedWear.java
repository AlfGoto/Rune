package com.alfgoto.rune.gameplay.greed;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.inventory.ItemStack;

/**
 * The price of Greed: the item wears out faster. It runs after Unbreaking (that listener is HIGH, this one HIGHEST),
 * so Unbreaking spares first and Greed multiplies what is left.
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
            event.setDamage(rules.wear(event.getDamage(), rank));
        }
    }
}
