package com.alfgoto.rune.gameplay.woodcutting;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Reads a Trait effect from the Rune Tool in a player's main hand. A Broken tool gives nothing. */
final class HeldAxe {

    private final ItemRegistry items;
    private final ActiveEffects active;

    HeldAxe(ItemRegistry items, ActiveEffects active) {
        this.items = items;
        this.active = active;
    }

    /** The total of {@code effectId} on the main hand tool, or 0 when it is not a working Rune Tool. */
    double value(Player player, String effectId) {
        ItemStack tool = player.getInventory().getItemInMainHand();
        if (tool.getType().isAir() || items.of(tool).isEmpty()) {
            return 0;
        }
        return Stacking.total(effectId, active.tool(player));
    }
}
