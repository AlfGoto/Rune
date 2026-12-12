package com.alfgoto.rune.gameplay.runes;

import java.util.UUID;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * One change of a Loadout, for {@link LoadoutGuard} (before) and {@link LoadoutChangeEvent} (after).
 *
 * <p>{@code fromRank} is 0 when the Rune was not installed; {@code toRank} is 0 when it is removed.
 * A Player Loadout has {@code player} set and no {@code gear}; a Rune Tool or Rune Armor has {@code gear}
 * (its owner is not known there, so {@code player} is null).
 */
public record LoadoutChange(
        @Nullable UUID player, @Nullable ItemStack gear, Rune rune, int fromRank, int toRank) {

    public boolean isInstall() {
        return fromRank == 0;
    }

    public boolean isUninstall() {
        return toRank == 0;
    }

    /** Whether the Rune goes away or loses Rank: the changes a guard may refuse. */
    public boolean isLoss() {
        return toRank < fromRank;
    }
}
