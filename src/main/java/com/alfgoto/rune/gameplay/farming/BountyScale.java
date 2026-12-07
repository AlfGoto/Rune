package com.alfgoto.rune.gameplay.farming;

import com.alfgoto.rune.gameplay.effects.Scale;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/** The {@code bounty} Scale: the player's charges divided by the most charges (0 with no player). */
public final class BountyScale implements Scale {

    public static final String ID = "bounty";

    private final Bounty bounty;

    public BountyScale(Bounty bounty) {
        this.bounty = bounty;
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public double at(@Nullable Player player, @Nullable ItemStack stack) {
        return player == null ? 0 : bounty.fraction(player.getUniqueId());
    }
}
