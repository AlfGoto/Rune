package com.alfgoto.rune.gameplay.playerrunes;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.PlayerLoadout;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The effect sources a player has from their Runes: the Runes on the player and the Runes (and Traits) of the
 * armor they wear. The values of the same effect add up (Stacking), so the same Rune on the player and in a
 * piece of armor stacks.
 */
public final class PlayerEffects {

    private final PlayerLoadout playerLoadout;
    private final ToolLoadout toolLoadout;

    public PlayerEffects(PlayerLoadout playerLoadout, ToolLoadout toolLoadout) {
        this.playerLoadout = playerLoadout;
        this.toolLoadout = toolLoadout;
    }

    /** Every source on the player and in the armor they wear. */
    public List<Stacking.Source> sources(Player player) {
        List<Stacking.Source> sources = new ArrayList<>(playerLoadout.sources(player.getUniqueId()));
        for (ItemStack piece : player.getInventory().getArmorContents()) {
            if (piece != null && !piece.getType().isAir()) {
                sources.addAll(toolLoadout.sources(piece, player));
            }
        }
        return sources;
    }

    /** The stacked value of {@code effectId} on the player and their armor. */
    public double total(Player player, String effectId) {
        return Stacking.total(effectId, sources(player));
    }
}
