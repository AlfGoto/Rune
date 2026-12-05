package com.alfgoto.rune.gameplay.finds;

import com.alfgoto.rune.gameplay.effects.Scale;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** The {@code trove} Scale: the player's charges divided by the most charges (0 with no player). */
public final class TroveScale implements Scale {

    public static final String ID = "trove";

    private final Trove trove;

    public TroveScale(Trove trove) {
        this.trove = trove;
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public double at(@Nullable Player player, @Nullable ItemStack stack) {
        return player == null ? 0 : trove.fraction(player.getUniqueId());
    }
}
