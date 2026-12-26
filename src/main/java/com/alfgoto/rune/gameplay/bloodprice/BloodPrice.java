package com.alfgoto.rune.gameplay.bloodprice;

import com.alfgoto.rune.gameplay.runes.ClickPrice;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.LongSupplier;
import java.util.function.Predicate;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * The Blood Price Rune: no cooldown on Active Runes, one click costs {@code cost} health points whatever the number
 * of Runes. Armor does not help (health is set, no damage). It never kills: with {@code cost} or less health left,
 * nothing fires. At least {@code gapMillis} between two paid clicks.
 */
public final class BloodPrice implements ClickPrice, Listener {

    private final Predicate<Player> hasRune;
    private final double cost;
    private final long gapMillis;
    private final LongSupplier clock;
    private final Map<UUID, Long> lastPaid = new HashMap<>();

    public BloodPrice(Predicate<Player> hasRune, double cost, long gapMillis, LongSupplier clock) {
        this.hasRune = hasRune;
        this.cost = cost;
        this.gapMillis = gapMillis;
        this.clock = clock;
    }

    @Override
    public boolean replacesCooldown(Player player) {
        return hasRune.test(player);
    }

    @Override
    public boolean mayClick(Player player) {
        Long last = lastPaid.get(player.getUniqueId());
        return player.getHealth() > cost && (last == null || clock.getAsLong() - last >= gapMillis);
    }

    @Override
    public void charge(Player player) {
        lastPaid.put(player.getUniqueId(), clock.getAsLong());
        player.setHealth(Math.max(0.5, player.getHealth() - cost));
        player.playHurtAnimation(0);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        lastPaid.remove(event.getPlayer().getUniqueId());
    }
}
