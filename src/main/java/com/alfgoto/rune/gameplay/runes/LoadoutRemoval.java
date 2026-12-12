package com.alfgoto.rune.gameplay.runes;

import java.util.Optional;
import net.kyori.adventure.text.Component;

/** The result of an uninstall: the removed Rune, or a refusal message from a {@link LoadoutGuard}, or neither (empty slot). */
public record LoadoutRemoval(Optional<ToolLoadout.Installed> removed, Optional<Component> refusal) {

    static LoadoutRemoval empty() {
        return new LoadoutRemoval(Optional.empty(), Optional.empty());
    }

    static LoadoutRemoval refused(Component message) {
        return new LoadoutRemoval(Optional.empty(), Optional.of(message));
    }

    static LoadoutRemoval of(ToolLoadout.Installed installed) {
        return new LoadoutRemoval(Optional.of(installed), Optional.empty());
    }
}
