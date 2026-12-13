package com.alfgoto.rune.gameplay.runes;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.LongSupplier;
import java.util.function.ToDoubleFunction;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

/**
 * The one place cooldowns live: per player and per key (a Rune id, or {@code trait:<id>} for a Trait). Kept in
 * memory: it resets when the server restarts or the player leaves.
 *
 * <p>{@link #start} applies the cooldown reduction (Recharge). Where it is read from is one
 * function given at construction (today the held tool, read through {@code ActiveEffects}; D5 moves it to the
 * player). The "is recharging" message is not built here: {@link #blocked} fires a {@link CooldownBlockedEvent}
 * that Feedback shows.
 */
public final class CooldownService implements Listener {

    private final ToDoubleFunction<Player> reductionPercent;
    private final LongSupplier millis;
    private final Map<UUID, Map<String, Long>> cooldowns = new HashMap<>();

    /** {@code reductionPercent} gives the cooldown reduction of a player, in percent (clamped by {@link Cooldowns}). */
    public CooldownService(ToDoubleFunction<Player> reductionPercent) {
        this(reductionPercent, System::currentTimeMillis);
    }

    /** {@code millis} is the clock, so tests can move time. */
    CooldownService(ToDoubleFunction<Player> reductionPercent, LongSupplier millis) {
        this.reductionPercent = reductionPercent;
        this.millis = millis;
    }

    /** Starts the cooldown of {@code key}, shortened by the player's reduction. Returns the seconds it lasts. */
    public double start(Player player, String key, double seconds) {
        double reduced = Cooldowns.reduce(seconds, reductionPercent.applyAsDouble(player));
        if (reduced > 0) {
            long ready = millis.getAsLong() + Math.round(reduced * 1000);
            cooldowns.computeIfAbsent(player.getUniqueId(), id -> new HashMap<>()).put(key, ready);
        }
        return reduced;
    }

    /**
     * Starts the cooldown of {@code key} so that it is ready {@code delaySeconds} plus the (reduced) {@code seconds}
     * from now: the cooldown counts from the end of an effect that lasts {@code delaySeconds} (Worm Form, D24). The
     * key stays blocked during the effect. When the effect really ends, call {@link #start} to count from the real
     * end. Returns the reduced cooldown seconds (without the delay).
     */
    public double startAfter(Player player, String key, double delaySeconds, double seconds) {
        double reduced = Cooldowns.reduce(seconds, reductionPercent.applyAsDouble(player));
        double total = Math.max(0, delaySeconds) + reduced;
        if (total > 0) {
            long ready = millis.getAsLong() + Math.round(total * 1000);
            cooldowns.computeIfAbsent(player.getUniqueId(), id -> new HashMap<>()).put(key, ready);
        }
        return reduced;
    }

    /** Seconds left before {@code key} is ready again for {@code player}, or 0 when it is ready. */
    public double remaining(UUID player, String key) {
        Map<String, Long> keys = cooldowns.get(player);
        Long ready = keys == null ? null : keys.get(key);
        if (ready == null) {
            return 0;
        }
        long left = ready - millis.getAsLong();
        if (left <= 0) {
            keys.remove(key);
            return 0;
        }
        return left / 1000.0;
    }

    /**
     * True when {@code key} is still recharging. Then it fires a {@link CooldownBlockedEvent} (for the action bar),
     * and the caller must stop. {@code tool} is the item that was used.
     */
    public boolean blocked(Player player, String key, ItemStack tool) {
        double left = remaining(player.getUniqueId(), key);
        if (left <= 0) {
            return false;
        }
        Bukkit.getPluginManager().callEvent(new CooldownBlockedEvent(player, key, left, tool));
        return true;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        cooldowns.remove(event.getPlayer().getUniqueId());
    }
}
