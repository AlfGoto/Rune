package com.alfgoto.rune.gameplay.curses;

import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;

/**
 * The Glass curse (docs/cursed-runes.md, "Glass"): more damage, less max health, both by Rank. The damage goes through
 * {@code PlayerDamage}; this class holds the numbers and the max health.
 */
public final class GlassCurse {

    /** Max health never goes under 1 heart. */
    public static final double MIN_HEALTH = 2;

    private static final String LAYER = "glass";

    /** Damage % and max health cut % at Rank 1, and what each Rank above adds. */
    public record Numbers(double damage, double damagePerRank, double healthCut, double healthCutPerRank) {

        /** The damage % at {@code rank}; 0 without the Rune. */
        public double damageAt(int rank) {
            return rank < 1 ? 0 : damage + damagePerRank * (rank - 1);
        }

        /** The % of max health taken at {@code rank}; 0 without the Rune. */
        public double healthCutAt(int rank) {
            return rank < 1 ? 0 : healthCut + healthCutPerRank * (rank - 1);
        }
    }

    private final AttributeLayers layers;

    public GlassCurse(AttributeLayers layers) {
        this.layers = layers;
    }

    /** Takes {@code cut}% of the max health of {@code player} (0 gives it back) and clamps the current health. */
    public void apply(Player player, double cut) {
        layers.cut(player, Attribute.MAX_HEALTH, LAYER, cut, MIN_HEALTH);
        AttributeInstance max = player.getAttribute(Attribute.MAX_HEALTH);
        if (cut > 0 && max != null && player.getHealth() > max.getValue()) {
            player.setHealth(max.getValue());
        }
    }

    public void clear(Player player) {
        layers.clear(player, Attribute.MAX_HEALTH, LAYER);
    }
}
