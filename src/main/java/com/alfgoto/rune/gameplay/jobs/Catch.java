package com.alfgoto.rune.gameplay.jobs;

import com.alfgoto.rune.text.Rarity;
import org.bukkit.inventory.ItemStack;

/**
 * What one catch in a Fishing Spot brought up (see {@link JobActionEvent#caught}).
 *
 * @param rarity the Rarity of the item; junk and vanilla items are Common
 * @param junk true for junk (stick, bone...)
 * @param family the id of the spot family, e.g. {@code ocean} or {@code cave}
 */
public record Catch(ItemStack item, Rarity rarity, boolean junk, String family) {

    public Catch {
        item = item.clone();
    }

    @Override
    public ItemStack item() {
        return item.clone();
    }
}
