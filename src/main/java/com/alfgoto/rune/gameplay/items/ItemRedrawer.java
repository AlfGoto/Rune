package com.alfgoto.rune.gameplay.items;

import org.bukkit.inventory.ItemStack;

/**
 * Writes on an item what follows from its data: its look (name, lore; Visuals) or its attack attributes
 * ({@code gameplay.weapons}). It is registered on the {@link ItemRegistry}; gameplay never depends on Visuals (ADR 0003).
 */
@FunctionalInterface
public interface ItemRedrawer {

    /** Rewrites its part of {@code stack} from scratch. Must be safe to call again. */
    void redraw(ItemStack stack, RuneItem item);
}
