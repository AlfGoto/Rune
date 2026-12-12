package com.alfgoto.rune.gameplay.runes;

import java.util.Optional;
import net.kyori.adventure.text.Component;

/**
 * A check asked <b>before</b> a Rune is uninstalled or goes down a Rank. Return a message (a lang key
 * component) to refuse: the Loadout stays as it is and the menu shows the message. Return empty to allow.
 * Register with {@link LoadoutGuards#register}.
 */
@FunctionalInterface
public interface LoadoutGuard {

    Optional<Component> check(LoadoutChange change);
}
