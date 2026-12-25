package com.alfgoto.rune.gameplay.curses;

import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;

/**
 * The Colossus curse (docs/cursed-runes.md, "Colossus"): more hearts and size, less move speed, all by Rank. The size
 * is not set here: it joins the Growth and Shrink sum ({@code AttributeRunes.addScaleBonus}), so their limits hold.
 */
public final class ColossusCurse {

    private static final String LAYER = "colossus";

    /** Hearts, size % and move speed cut % at Rank 1, and what each Rank above adds. */
    public record Numbers(
            double hearts,
            double heartsPerRank,
            double size,
            double sizePerRank,
            double speedCut,
            double speedCutPerRank) {

        /** The hearts at {@code rank}; 0 without the Rune. */
        public double heartsAt(int rank) {
            return rank < 1 ? 0 : hearts + heartsPerRank * (rank - 1);
        }

        /** The size % at {@code rank}; 0 without the Rune. */
        public double sizeAt(int rank) {
            return rank < 1 ? 0 : size + sizePerRank * (rank - 1);
        }

        /** The % of move speed taken at {@code rank}; 0 without the Rune. */
        public double speedCutAt(int rank) {
            return rank < 1 ? 0 : speedCut + speedCutPerRank * (rank - 1);
        }
    }

    private final AttributeLayers layers;

    public ColossusCurse(AttributeLayers layers) {
        this.layers = layers;
    }

    /** Sets the hearts and the speed cut of {@code player} (rank 0 gives both back) and clamps the health. */
    public void apply(Player player, Numbers numbers, int rank) {
        // 1 heart = 2 HP.
        layers.set(
                player,
                Attribute.MAX_HEALTH,
                LAYER,
                numbers.heartsAt(rank) * 2,
                AttributeModifier.Operation.ADD_NUMBER);
        layers.cut(player, Attribute.MOVEMENT_SPEED, LAYER, numbers.speedCutAt(rank), 0);
        var max = player.getAttribute(Attribute.MAX_HEALTH);
        if (max != null && player.getHealth() > max.getValue()) {
            player.setHealth(max.getValue());
        }
    }

    public void clear(Player player) {
        layers.clear(player, Attribute.MAX_HEALTH, LAYER);
        layers.clear(player, Attribute.MOVEMENT_SPEED, LAYER);
    }
}
