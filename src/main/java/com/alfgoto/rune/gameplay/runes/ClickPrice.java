package com.alfgoto.rune.gameplay.runes;

import org.bukkit.entity.Player;

/**
 * A price on the right-click of Active Runes, instead of a cooldown (the Blood Price Rune,
 * docs/cursed-runes/blood-price.md). Set once with {@link ActiveRunes#priceWith}. {@link #NONE} = every Rune keeps
 * its cooldown.
 */
public interface ClickPrice {

    ClickPrice NONE = new ClickPrice() {
        @Override
        public boolean replacesCooldown(Player player) {
            return false;
        }

        @Override
        public boolean mayClick(Player player) {
            return true;
        }

        @Override
        public void charge(Player player) {}
    };

    /** True: this player pays for a click and the Runes of the tool have no cooldown. */
    boolean replacesCooldown(Player player);

    /** False: nothing fires (cannot pay, or clicking too fast). Only asked when {@link #replacesCooldown}. */
    boolean mayClick(Player player);

    /** One click made at least one Rune fire (an echo does not count): pay once. */
    void charge(Player player);
}
