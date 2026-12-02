package com.alfgoto.rune.gameplay.playerrunes;

import com.alfgoto.rune.foundations.config.RuneConfig;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.UUID;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.plugin.Plugin;

/**
 * Aegis (docs/player-runes.md): absorption hearts that refill. The Rune raises {@code Attribute.MAX_ABSORPTION}
 * with its own modifier key so the hearts can exist, then every N seconds adds one heart (2 HP) up to its own
 * max. The timer runs whether or not the player takes damage. Absorption above the Rune's max (a golden apple)
 * is left alone and never lowered. Removing the Rune removes the modifier and the absorption it gave (what is
 * left above the new max). Run a few times a second, like {@link AttributeRunes}.
 */
public final class AegisRune implements Listener {

    /** HP of one heart. */
    private static final double HEART = 2;

    /** The numbers of {@code runes.aegis} in config.yml. */
    public record Settings(double base, double perRank, double delayBase, double delayPerRank, double delayMin) {

        public static Optional<Settings> from(RuneConfig config) {
            OptionalDouble base = config.runeNumber(PlayerRuneIds.AEGIS, "base");
            OptionalDouble perRank = config.runeNumber(PlayerRuneIds.AEGIS, "per-rank");
            OptionalDouble delayBase = config.runeNumber(PlayerRuneIds.AEGIS, "delay-base");
            OptionalDouble delayPerRank = config.runeNumber(PlayerRuneIds.AEGIS, "delay-per-rank");
            OptionalDouble delayMin = config.runeNumber(PlayerRuneIds.AEGIS, "delay-min");
            if (base.isEmpty()
                    || perRank.isEmpty()
                    || delayBase.isEmpty()
                    || delayPerRank.isEmpty()
                    || delayMin.isEmpty()) {
                return Optional.empty();
            }
            return Optional.of(new Settings(
                    base.getAsDouble(),
                    perRank.getAsDouble(),
                    delayBase.getAsDouble(),
                    delayPerRank.getAsDouble(),
                    delayMin.getAsDouble()));
        }

        /** Seconds between two refills at {@code rank}: {@code delay-base + delay-per-rank x (rank - 1)}, never below {@code delay-min}. */
        public double delaySeconds(int rank) {
            return Math.max(delayMin, delayBase + delayPerRank * (rank - 1));
        }

        /** The Rank that gives {@code maxAbsorption} HP (the Rune's stacked value). At least 1. */
        public int rankOf(double maxAbsorption) {
            if (perRank <= 0) {
                return 1;
            }
            return Math.max(1, (int) Math.round((maxAbsorption - base) / perRank) + 1);
        }
    }

    private final Plugin plugin;
    private final PlayerEffects effects;
    private final Settings settings;
    private final NamespacedKey key;
    /** Ticks since the last refill (or since the Rune was installed), per player with the Rune. */
    private final Map<UUID, Integer> elapsed = new HashMap<>();

    public AegisRune(Plugin plugin, PlayerEffects effects, Settings settings) {
        this.plugin = plugin;
        this.effects = effects;
        this.settings = settings;
        this.key = new NamespacedKey(plugin, "aegis");
    }

    /** Called every {@code ticks} ticks for every online player. */
    public void run(int ticks) {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            tick(player, ticks);
        }
    }

    /** Sets the modifier from the Rune the player has now, then moves the refill timer on by {@code ticks}. */
    public void tick(Player player, int ticks) {
        double max = Math.max(0, effects.total(player, PlayerRuneIds.AEGIS));
        AttributeInstance attribute = player.getAttribute(Attribute.MAX_ABSORPTION);
        if (max <= 0) {
            if (elapsed.remove(player.getUniqueId()) != null || (attribute != null && attribute.getModifier(key) != null)) {
                remove(player, attribute);
            }
            return;
        }
        if (attribute != null) {
            AttributeModifier current = attribute.getModifier(key);
            if (current == null || current.getAmount() != max) {
                attribute.removeModifier(key);
                attribute.addTransientModifier(
                        new AttributeModifier(key, max, AttributeModifier.Operation.ADD_NUMBER));
            }
        }
        long delayTicks = Math.max(1, Math.round(settings.delaySeconds(settings.rankOf(max)) * 20));
        long time = elapsed.merge(player.getUniqueId(), ticks, Integer::sum);
        while (time >= delayTicks) {
            time -= delayTicks;
            // Only tops up to the Rune's own max: more absorption (a golden apple) is left alone.
            double now = player.getAbsorptionAmount();
            if (now < max) {
                player.setAbsorptionAmount(Math.min(max, now + HEART));
            }
        }
        elapsed.put(player.getUniqueId(), (int) time);
    }

    /** Removes the modifier and the absorption above what is still allowed (other sources keep their own max). */
    private void remove(Player player, AttributeInstance attribute) {
        if (attribute != null) {
            attribute.removeModifier(key);
        }
        double allowed = attribute == null ? 0 : Math.max(0, attribute.getValue());
        if (player.getAbsorptionAmount() > allowed) {
            player.setAbsorptionAmount(allowed);
        }
    }

    /** Removes the modifier and the Rune's absorption from every online player (on shutdown). */
    public void clear() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            elapsed.remove(player.getUniqueId());
            AttributeInstance attribute = player.getAttribute(Attribute.MAX_ABSORPTION);
            if (attribute != null && attribute.getModifier(key) != null) {
                remove(player, attribute);
            }
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        elapsed.remove(event.getPlayer().getUniqueId());
        tick(event.getPlayer(), 0);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        elapsed.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        elapsed.remove(player.getUniqueId());
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) {
                tick(player, 0);
            }
        });
    }
}
