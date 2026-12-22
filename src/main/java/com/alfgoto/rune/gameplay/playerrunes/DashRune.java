package com.alfgoto.rune.gameplay.playerrunes;

import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.foundations.input.DoubleTapEvent;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import java.util.List;
import java.util.OptionalDouble;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

/**
 * The Dash Rune on foot (docs/jobs/agility.md): double-tap a movement key to dash that way. The value of the
 * effect is the distance in blocks; several sources add up into one longer Dash, with the cooldown of the best
 * single source. Only the player's velocity is set: walls stop the player and fall damage stays.
 *
 * <p>Not to be mixed up with {@code gameplay.area.Dash}, the push of Tree / Ore / Dig Dash towards a block.
 */
public final class DashRune implements Listener {

    private final ActiveEffects effects;
    private final CooldownService cooldowns;
    private final Settings settings;

    /**
     * @param base distance (blocks) at Rank 1
     * @param perRank blocks added per Rank
     * @param cooldown seconds at Rank 1
     * @param cooldownPerRank seconds added per Rank (negative)
     * @param minCooldown the cooldown never goes below this, whatever reduces it
     * @param lift upward speed of the push, so ground friction does not stop it
     * @param groundTravel blocks travelled per block/tick of push from the ground (vanilla physics)
     * @param airTravel the same from the air, where there is less friction
     */
    public record Settings(
            double base,
            double perRank,
            double cooldown,
            double cooldownPerRank,
            double minCooldown,
            double lift,
            double groundTravel,
            double airTravel) {

        /** The numbers of {@code runes.dash}. */
        public static Settings from(RuneConfig config) {
            return new Settings(
                    number(config, "base"),
                    number(config, "per-rank"),
                    number(config, "cooldown"),
                    number(config, "cooldown-per-rank"),
                    number(config, "min-cooldown"),
                    number(config, "lift"),
                    number(config, "ground-travel"),
                    number(config, "air-travel"));
        }

        private static double number(RuneConfig config, String key) {
            OptionalDouble value = config.runeNumber(PlayerRuneIds.DASH, key);
            return value.orElseThrow(() -> new IllegalStateException("Config 'runes.dash." + key + "' is missing"));
        }

        /** The cooldown of a Dash at {@code rank}, never below the floor. */
        public double cooldownAt(int rank) {
            return Math.max(minCooldown, cooldown + cooldownPerRank * (rank - 1));
        }

        /** The cooldown of one source that gives {@code distance} blocks: that of the Rank with this distance. */
        public double cooldownFor(double distance) {
            int rank = perRank > 0 ? (int) Math.max(1, Math.round((distance - base) / perRank) + 1) : 1;
            return cooldownAt(rank);
        }

        /** The push speed (blocks per tick) that carries the player {@code distance} blocks. */
        public double speed(double distance, boolean onGround) {
            return distance / (onGround ? groundTravel : airTravel);
        }
    }

    public DashRune(ActiveEffects effects, CooldownService cooldowns, Settings settings) {
        this.effects = effects;
        this.cooldowns = cooldowns;
        this.settings = settings;
    }

    @EventHandler
    public void onDoubleTap(DoubleTapEvent event) {
        Player player = event.player();
        if (event.sneaking() || !onFoot(player)) {
            return;
        }
        List<Stacking.Source> sources = effects.sources(player);
        double distance = Stacking.total(PlayerRuneIds.DASH, sources);
        if (distance <= 0 || cooldowns.blocked(player, PlayerRuneIds.DASH, ItemStack.empty())) {
            return;
        }
        // Several sources: the shortest cooldown of them counts.
        double seconds = sources.stream()
                .filter(source -> source.effectId().equals(PlayerRuneIds.DASH) && source.value() > 0)
                .mapToDouble(source -> settings.cooldownFor(source.value()))
                .min()
                .orElseThrow();
        Location from = player.getLocation();
        Vector push = event.direction()
                .heading(from.getYaw())
                .multiply(settings.speed(distance, player.isOnGround()))
                .setY(settings.lift());
        cooldowns.start(player, PlayerRuneIds.DASH, seconds, settings.minCooldown());
        EffectUsedEvent.fire(player, PlayerRuneIds.DASH, from, List.of(), distance);
        player.setVelocity(push);
    }

    private static boolean onFoot(Player player) {
        return player.getGameMode() != GameMode.SPECTATOR
                && !player.isDead()
                && player.getVehicle() == null
                && !player.isGliding()
                && !player.isFlying();
    }
}
