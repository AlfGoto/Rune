package com.alfgoto.rune.gameplay.curses;

import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityRegainHealthEvent.RegainReason;

/**
 * The Berserk curse (docs/cursed-runes.md, "Berserk"): the lower your health, the more damage; food never heals you and
 * other healing is cut by Rank. The damage goes through {@code PlayerDamage}; this class holds the numbers.
 */
public final class BerserkCurse {

    /** The last heart: the maximum bonus is reached here. */
    public static final double LAST_HEART = 2;

    /** Max damage % and healing cut % at Rank 1, and what each Rank above adds. */
    public record Numbers(double damage, double damagePerRank, double healCut, double healCutPerRank) {

        /** The max damage % at {@code rank}; 0 without the Rune. */
        public double damageAt(int rank) {
            return rank < 1 ? 0 : damage + damagePerRank * (rank - 1);
        }

        /** The % of healing taken away at {@code rank}; 0 without the Rune. */
        public double healCutAt(int rank) {
            return rank < 1 ? 0 : Math.min(100, healCut + healCutPerRank * (rank - 1));
        }
    }

    private BerserkCurse() {}

    /** 0 at full health, 1 at the last heart, evenly between. */
    public static double missing(double health, double maxHealth) {
        double span = maxHealth - LAST_HEART;
        if (span <= 0) {
            return 1;
        }
        return Math.max(0, Math.min(1, (maxHealth - health) / span));
    }

    public static double missing(Player player) {
        AttributeInstance max = player.getAttribute(Attribute.MAX_HEALTH);
        return missing(player.getHealth(), max == null ? 20 : max.getValue());
    }

    /** The damage % now: the max of the Rank times how much health is missing. */
    public static double damagePercent(double maxPercent, double missing) {
        return maxPercent * missing;
    }

    /** Natural regeneration from a full food bar never heals a Berserk player. Golden apples (EATING) still do. */
    public static boolean isFood(RegainReason reason) {
        return reason == RegainReason.SATIATED;
    }

    /** The amount healed after the cut. It multiplies, so a second cut would multiply too. */
    public static double healed(double amount, double cutPercent) {
        return amount * (1 - cutPercent / 100);
    }
}
