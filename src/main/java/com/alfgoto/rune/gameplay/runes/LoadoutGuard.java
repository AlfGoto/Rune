package com.alfgoto.rune.gameplay.runes;

import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.inventory.ItemStack;

/**
 * A check asked <b>before</b> a Rune is uninstalled or goes down a Rank. Return a message (a lang key
 * component) to refuse: the Loadout stays as it is and the menu shows the message. Return empty to allow.
 * Register with {@link LoadoutGuards#register}. It is also asked just to show the message (menus) and before
 * an Upgrade, so {@link #check} must change nothing.
 */
@FunctionalInterface
public interface LoadoutGuard {

    Optional<Component> check(LoadoutChange change);

    /** {@code rune} moved from {@code from} to {@code to} (an Upgrade): move what this guard saved on the item. */
    default void carry(ItemStack from, ItemStack to, Rune rune) {}
}
