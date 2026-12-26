package com.alfgoto.rune.gameplay.bloodprice;

import com.alfgoto.rune.gameplay.runes.ClickPrice;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import java.util.function.Predicate;
import org.bukkit.entity.Player;

/**
 * The Blood Price Rune: no cooldown on active effects that have one (tool Runes, Dash, Relics), one input costs
 * {@code cost} health points whatever the number of effects. Armor does not help (health is set, no damage). It never kills: with {@code cost} or less health left,
 * nothing fires. At least {@code gapSeconds} between two paid clicks.
 */
public final class BloodPrice implements ClickPrice {

    private static final String KEY = "blood_price";

    private final Predicate<Player> hasRune;
    private final double cost;
    private final double gapSeconds;
    private final CooldownService cooldowns;

    public BloodPrice(Predicate<Player> hasRune, double cost, double gapSeconds, CooldownService cooldowns) {
        this.hasRune = hasRune;
        this.cost = cost;
        this.gapSeconds = gapSeconds;
        this.cooldowns = cooldowns;
    }

    @Override
    public boolean replacesCooldown(Player player) {
        return hasRune.test(player);
    }

    @Override
    public boolean mayClick(Player player) {
        return player.getHealth() > cost && cooldowns.remaining(player.getUniqueId(), KEY) <= 0;
    }

    @Override
    public void charge(Player player) {
        // Floor = the gap: Recharge never shortens it.
        cooldowns.start(player, KEY, gapSeconds, gapSeconds);
        player.setHealth(player.getHealth() - cost);
        player.playHurtAnimation(0);
    }
}
