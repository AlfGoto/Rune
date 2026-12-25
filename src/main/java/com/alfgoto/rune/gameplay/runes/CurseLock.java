package com.alfgoto.rune.gameplay.runes;

import com.alfgoto.rune.storage.PlayerStorage;
import com.alfgoto.rune.text.Rarity;
import com.alfgoto.rune.text.Text;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import org.bukkit.NamespacedKey;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

/**
 * The curse locks (docs/cursed-runes/lock.md): an installed Cursed Rune can't be removed for
 * {@code curse-lock.ticks}.
 *
 * <p>When it was installed is saved next to the Loadout, as {@code id:fullTime:gameTime;…}: on the item
 * ({@code rune:curse_lock}) or in the player's storage ({@code rune/curse_lock}). The lock ends when either clock
 * of the main world has run long enough. Full time jumps when the night is slept through; game time only counts
 * ticks played, so a stopped or turned back clock never locks for longer.
 */
public final class CurseLock implements LoadoutGuard, Listener {

    /** The two clocks of the main world. */
    public record Time(long full, long game) {}

    private static final String PLAYER_KEY = "rune/curse_lock";
    private static final long TICKS_PER_SECOND = 20;
    private static final long TICKS_PER_MINUTE = 60 * TICKS_PER_SECOND;

    private final PlayerStorage storage;
    private final Supplier<Time> clock;
    private final long lockTicks;
    private final NamespacedKey itemKey;

    public CurseLock(Plugin plugin, PlayerStorage storage, Supplier<Time> clock, long lockTicks) {
        this.storage = storage;
        this.clock = clock;
        this.lockTicks = lockTicks;
        this.itemKey = new NamespacedKey(plugin, "curse_lock");
    }

    /** Ticks before the Rune of this item unlocks; 0 when it is free. */
    public long ticksLeft(ItemStack gear, Rune rune) {
        return ticksLeft(read(gear).get(rune.id()));
    }

    /** Ticks before this Player Rune unlocks; 0 when it is free. */
    public long ticksLeft(UUID player, Rune rune) {
        return ticksLeft(read(player).get(rune.id()));
    }

    private long ticksLeft(@Nullable Time installed) {
        if (installed == null) {
            return 0;
        }
        Time now = clock.get();
        long passed = Math.max(0, Math.max(now.full() - installed.full(), now.game() - installed.game()));
        return Math.max(0, lockTicks - passed);
    }

    @Override
    public Optional<Component> check(LoadoutChange change) {
        if (!change.rune().rarity().isCursed()) {
            return Optional.empty();
        }
        long left = 0;
        if (change.gear() != null) {
            left = ticksLeft(change.gear(), change.rune());
        } else if (change.player() != null) {
            left = ticksLeft(change.player(), change.rune());
        }
        return left > 0 ? Optional.of(message(left)) : Optional.empty();
    }

    /** "Locked for 30 min": minutes rounded up, seconds under one minute. */
    static Component message(long ticks) {
        boolean minutes = ticks >= TICKS_PER_MINUTE;
        long unit = minutes ? TICKS_PER_MINUTE : TICKS_PER_SECOND;
        Component amount = Component.text((ticks + unit - 1) / unit);
        Component message = minutes
                ? Text.translatable("rune.curse_lock.minutes", "Cursed: locked for %s min.", amount)
                : Text.translatable("rune.curse_lock.seconds", "Cursed: locked for %s s.", amount);
        return message.color(Rarity.CURSED.color());
    }

    @Override
    public void carry(ItemStack from, ItemStack to, Rune rune) {
        if (!rune.rarity().isCursed()) {
            return;
        }
        Map<String, Time> stamps = read(to);
        Time old = read(from).get(rune.id());
        if (old == null) {
            stamps.remove(rune.id());
        } else {
            stamps.put(rune.id(), old);
        }
        write(to, stamps);
    }

    /** Stamps a Cursed Rune when it is installed, forgets it when it is removed. */
    @EventHandler
    public void onLoadoutChange(LoadoutChangeEvent event) {
        LoadoutChange change = event.change();
        if (!change.rune().rarity().isCursed() || !(change.isInstall() || change.isUninstall())) {
            return;
        }
        ItemStack gear = change.gear();
        UUID player = change.player();
        if (gear != null) {
            write(gear, stamped(read(gear), change));
        } else if (player != null) {
            write(player, stamped(read(player), change));
        }
    }

    private Map<String, Time> stamped(Map<String, Time> stamps, LoadoutChange change) {
        if (change.isInstall()) {
            stamps.put(change.rune().id(), clock.get());
        } else {
            stamps.remove(change.rune().id());
        }
        return stamps;
    }

    private Map<String, Time> read(ItemStack gear) {
        if (!gear.hasItemMeta()) {
            return new LinkedHashMap<>();
        }
        return parse(gear.getItemMeta().getPersistentDataContainer().get(itemKey, PersistentDataType.STRING));
    }

    private Map<String, Time> read(UUID player) {
        return parse(storage.get(player, PLAYER_KEY).orElse(null));
    }

    private void write(ItemStack gear, Map<String, Time> stamps) {
        gear.editMeta(meta -> {
            if (stamps.isEmpty()) {
                meta.getPersistentDataContainer().remove(itemKey);
            } else {
                meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, format(stamps));
            }
        });
    }

    private void write(UUID player, Map<String, Time> stamps) {
        if (stamps.isEmpty()) {
            storage.remove(player, PLAYER_KEY);
        } else {
            storage.set(player, PLAYER_KEY, format(stamps));
        }
    }

    private static Map<String, Time> parse(@Nullable String raw) {
        Map<String, Time> stamps = new LinkedHashMap<>();
        if (raw == null || raw.isEmpty()) {
            return stamps;
        }
        for (String entry : raw.split(";")) {
            String[] parts = entry.split(":");
            if (parts.length != 3) {
                continue;
            }
            try {
                stamps.put(parts[0], new Time(Long.parseLong(parts[1]), Long.parseLong(parts[2])));
            } catch (NumberFormatException e) {
                // a damaged entry is skipped
            }
        }
        return stamps;
    }

    private static String format(Map<String, Time> stamps) {
        StringBuilder raw = new StringBuilder();
        stamps.forEach((id, time) -> {
            if (!raw.isEmpty()) {
                raw.append(';');
            }
            raw.append(id).append(':').append(time.full()).append(':').append(time.game());
        });
        return raw.toString();
    }
}
