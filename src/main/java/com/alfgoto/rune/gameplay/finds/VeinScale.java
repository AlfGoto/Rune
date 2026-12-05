package com.alfgoto.rune.gameplay.finds;

import com.alfgoto.rune.gameplay.effects.Scale;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** The {@code vein} Scale: the player's charges divided by the most charges (0 with no player). */
public final class VeinScale implements Scale {

    public static final String ID = "vein";

    private final Vein vein;

    public VeinScale(Vein vein) {
        this.vein = vein;
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public double at(@Nullable Player player, @Nullable ItemStack stack) {
        return player == null ? 0 : vein.fraction(player.getUniqueId());
    }
}
