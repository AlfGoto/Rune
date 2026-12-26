package com.alfgoto.rune.gameplay.runes;

import org.bukkit.entity.Player;

/**
 * A price on every active effect that has a cooldown (tool Runes, Dash, Relics), instead of the cooldown (the Blood
 * Price Rune, docs/cursed-runes/blood-price.md). Set once with {@link Activations#priceWith}. {@link #NONE} = every
 * effect keeps its cooldown.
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

    /** True: this player pays for an input and the effects with a cooldown have none. */
    boolean replacesCooldown(Player player);

    /** False: effects with a cooldown do not fire (cannot pay, or too fast). Only asked when {@link #replacesCooldown}. */
    boolean mayClick(Player player);

    /** One input made at least one effect with a cooldown start (an echo or a turn-off does not count): pay once. */
    void charge(Player player);
}
