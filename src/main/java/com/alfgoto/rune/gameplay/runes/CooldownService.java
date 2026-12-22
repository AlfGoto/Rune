package com.alfgoto.rune.gameplay.runes;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
 * memory: it resets when the server restarts or the player leaves (except the keys of {@link #keepThroughRelog}).
 *
 * <p>{@link #start} applies the cooldown reduction (Recharge). Where it is read from is one function given at
 * construction (the player's Runes, read through {@code ActiveEffects}: D5). The "is recharging" message is not
 * built here: {@link #blocked} fires a {@link CooldownBlockedEvent} that Feedback shows. {@link #sweep(Player)}
 * fires a {@link CooldownReadyEvent} when a cooldown ends.
 */
public final class CooldownService implements Listener {

    private final ToDoubleFunction<Player> reductionPercent;
    private final LongSupplier millis;
    private final Map<UUID, Map<String, Entry>> cooldowns = new HashMap<>();
    private final Set<String> keptThroughRelog = new HashSet<>();

    /** When a key is ready, and how long its cooldown lasted (for the "ready again" event). */
    private record Entry(long ready, double seconds) {}

    /** {@code reductionPercent} gives the cooldown reduction of a player, in percent (clamped by {@link Cooldowns}). */
    public CooldownService(ToDoubleFunction<Player> reductionPercent) {
        this(reductionPercent, System::currentTimeMillis);
    }

    /** {@code millis} is the clock, so tests can move time. */
    CooldownService(ToDoubleFunction<Player> reductionPercent, LongSupplier millis) {
        this.reductionPercent = reductionPercent;
        this.millis = millis;
    }

    /**
     * The cooldown of {@code key} is not forgotten when the player leaves: for a very long one, that a relog must not
     * reset (Chum). It still resets when the server restarts.
     */
    public void keepThroughRelog(String key) {
        keptThroughRelog.add(key);
    }

    /** Starts the cooldown of {@code key}, shortened by the player's reduction. Returns the seconds it lasts. */
    public double start(Player player, String key, double seconds) {
        return start(player, key, seconds, 0);
    }

    /** Same, but no reduction brings it below {@code floorSeconds} (the Dash Rune: never below 4 s). */
    public double start(Player player, String key, double seconds, double floorSeconds) {
        double reduced =
                Math.max(floorSeconds, Cooldowns.reduce(seconds, reductionPercent.applyAsDouble(player)));
        if (reduced > 0) {
            long ready = millis.getAsLong() + Math.round(reduced * 1000);
            cooldowns.computeIfAbsent(player.getUniqueId(), id -> new HashMap<>()).put(key, new Entry(ready, reduced));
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
            cooldowns.computeIfAbsent(player.getUniqueId(), id -> new HashMap<>()).put(key, new Entry(ready, reduced));
        }
        return reduced;
    }

    /** Seconds left before {@code key} is ready again for {@code player}, or 0 when it is ready. */
    public double remaining(UUID player, String key) {
        Map<String, Entry> keys = cooldowns.get(player);
        Entry entry = keys == null ? null : keys.get(key);
        if (entry == null) {
            return 0;
        }
        long left = entry.ready() - millis.getAsLong();
        // An ended cooldown stays until sweep() fires its CooldownReadyEvent.
        return left <= 0 ? 0 : left / 1000.0;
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

    /**
     * Ends the cooldowns of {@code player} that are over and fires one {@link CooldownReadyEvent} for each (once:
     * the key is removed). Run it a few times per second ({@link Heartbeat}, see HeartbeatModule). A key started
     * again before the sweep gets no event for the old cooldown.
     */
    public void sweep(Player player) {
        Map<String, Entry> keys = cooldowns.get(player.getUniqueId());
        if (keys == null) {
            return;
        }
        long now = millis.getAsLong();
        for (Map.Entry<String, Entry> key : List.copyOf(keys.entrySet())) {
            if (key.getValue().ready() > now) {
                continue;
            }
            keys.remove(key.getKey());
            Bukkit.getPluginManager()
                    .callEvent(new CooldownReadyEvent(player, key.getKey(), key.getValue().seconds()));
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        cooldowns.computeIfPresent(event.getPlayer().getUniqueId(), (id, keys) -> {
            keys.keySet().retainAll(keptThroughRelog);
            return keys.isEmpty() ? null : keys;
        });
    }
}
