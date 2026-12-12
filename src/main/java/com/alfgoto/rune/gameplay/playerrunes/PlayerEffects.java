package com.alfgoto.rune.gameplay.playerrunes;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.List;
import org.bukkit.entity.Player;

/**
 * Thin wrapper over {@link ActiveEffects} for the callers not migrated yet (Aegis, Double Jump, Finds).
 * New code reads {@link ActiveEffects} directly.
 */
public final class PlayerEffects {

    private final ActiveEffects active;

    public PlayerEffects(ActiveEffects active) {
        this.active = active;
    }

    /** Every source on the player and in the armor they wear. */
    public List<Stacking.Source> sources(Player player) {
        return active.sources(player);
    }

    /** The stacked value of {@code effectId} on the player and their armor. */
    public double total(Player player, String effectId) {
        return active.total(player, effectId);
    }
}
