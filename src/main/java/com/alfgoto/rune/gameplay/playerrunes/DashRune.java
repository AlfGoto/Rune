package com.alfgoto.rune.gameplay.playerrunes;

import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.foundations.input.Direction;
import com.alfgoto.rune.foundations.input.DoubleTapEvent;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.Activation;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.Activations;
import java.util.List;
import java.util.OptionalDouble;
import java.util.function.BooleanSupplier;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.util.Vector;

/**
 * The Dash Rune on foot (docs/jobs/agility.md): double-tap a movement key to dash that way (gliding is
 * {@link DashGlide}, boats and mounts {@link DashRide}). The value of the effect is the distance in blocks; several
 * sources add up into one longer Dash, with the cooldown of the best single source. Only the player's velocity is set:
 * walls stop the player and fall damage stays.
 *
 * <p>Not to be mixed up with {@code gameplay.area.Dash}, the push of Tree / Ore / Dig Dash towards a block.
 */
public final class DashRune implements Listener {

    private final ActiveEffects effects;
    private final Settings settings;
    private final Activations activations;

    /**
     * @param base distance (blocks) at Rank 1
     * @param perRank blocks added per Rank
     * @param cooldown seconds at Rank 1
     * @param cooldownPerRank seconds added per Rank (negative)
     * @param minCooldown the cooldown never goes below this, whatever reduces it
     * @param lift upward speed of the push, so ground friction does not stop it
     * @param groundTravel blocks travelled per block/tick of push from the ground (vanilla physics)
     * @param airTravel the same from the air, where there is less friction
     * @param boostPerRank gliding boost speed added per Rank, as a share of a normal rocket (0.2 = +20%)
     * @param glideDelayTicks ticks after the wings open during which Space does not boost
     */
    public record Settings(
            double base,
            double perRank,
            double cooldown,
            double cooldownPerRank,
            double minCooldown,
            double lift,
            double groundTravel,
            double airTravel,
            double boostPerRank,
            int glideDelayTicks) {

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
                    number(config, "air-travel"),
                    number(config, "boost-per-rank"),
                    (int) number(config, "glide-delay-ticks"));
        }

        static double number(RuneConfig config, String key) {
            OptionalDouble value = config.runeNumber(PlayerRuneIds.DASH, key);
            return value.orElseThrow(() -> new IllegalStateException("Config 'runes.dash." + key + "' is missing"));
        }

        /** The distance (blocks) of a Dash at {@code rank}: what a Trait with a built-in Dash of that Rank gives. */
        public double distanceAt(int rank) {
            return base + perRank * (rank - 1);
        }

        /** The cooldown of a Dash at {@code rank}, never below the floor. */
        public double cooldownAt(int rank) {
            return Math.max(minCooldown, cooldown + cooldownPerRank * (rank - 1));
        }

        /** The cooldown of one source that gives {@code distance} blocks: that of the Rank with this distance. */
        public double cooldownFor(double distance) {
            return cooldownAt(rankFor(distance));
        }

        /** The Rank of one source that gives {@code distance} blocks. */
        private int rankFor(double distance) {
            return perRank > 0 ? (int) Math.max(1, Math.round((distance - base) / perRank) + 1) : 1;
        }

        /** Several sources: the shortest cooldown of them counts. There must be a Dash among {@code sources}. */
        public double shortestCooldown(List<Stacking.Source> sources) {
            return sources.stream()
                    .filter(Settings::isDash)
                    .mapToDouble(source -> cooldownFor(source.value()))
                    .min()
                    .orElseThrow();
        }

        /** The gliding boost speed of one source at {@code rank}: 1 = a normal rocket. */
        public double boostAt(int rank) {
            return 1 + boostPerRank * (rank - 1);
        }

        /** The boost speeds of every source add up; 0 without a Dash. */
        public double boost(List<Stacking.Source> sources) {
            return sources.stream()
                    .filter(Settings::isDash)
                    .mapToDouble(source -> boostAt(rankFor(source.value())))
                    .sum();
        }

        /**
         * The one Dash use of every mode (foot, gliding, boat, mount): the key {@code dash}, the shortest cooldown of
         * the sources, never below the floor (Recharge included), and no "used" message.
         */
        public Activation use(List<Stacking.Source> sources, BooleanSupplier run, BooleanSupplier again) {
            return Activation.of(
                            PlayerRuneIds.DASH,
                            Component.translatable("rune.item.dash", "Dash"),
                            shortestCooldown(sources),
                            run)
                    .withAgain(again)
                    .withFloor(minCooldown)
                    .asQuiet();
        }

        private static boolean isDash(Stacking.Source source) {
            return source.effectId().equals(PlayerRuneIds.DASH) && source.value() > 0;
        }

        /** The push speed (blocks per tick) that carries the player {@code distance} blocks. */
        public double speed(double distance, boolean onGround) {
            return distance / (onGround ? groundTravel : airTravel);
        }
    }

    public DashRune(ActiveEffects effects, Settings settings, Activations activations) {
        this.effects = effects;
        this.settings = settings;
        this.activations = activations;
    }

    @EventHandler
    public void onDoubleTap(DoubleTapEvent event) {
        Player player = event.player();
        if (event.sneaking() || !onFoot(player)) {
            return;
        }
        List<Stacking.Source> sources = effects.sources(player);
        double distance = Stacking.total(PlayerRuneIds.DASH, sources);
        if (distance <= 0) {
            return;
        }
        // The echo dashes the same way, from the look of that moment, if the player is still on foot.
        activations.use(
                player,
                new Activations.Input(Activations.Input.Kind.DOUBLE_TAP, null),
                List.of(settings.use(
                        sources,
                        () -> dash(player, event.direction(), distance),
                        () -> onFoot(player) && dash(player, event.direction(), distance))));
    }

    /** The Dash itself, with no cooldown: the first use and its echo. */
    private boolean dash(Player player, Direction direction, double distance) {
        Location from = player.getLocation();
        Vector push = direction.heading(from.getYaw())
                .multiply(settings.speed(distance, player.isOnGround()))
                .setY(settings.lift());
        EffectUsedEvent.fire(player, PlayerRuneIds.DASH, from, List.of(), distance);
        player.setVelocity(push);
        return true;
    }

    private static boolean onFoot(Player player) {
        return player.getGameMode() != GameMode.SPECTATOR
                && !player.isDead()
                && player.getVehicle() == null
                && !player.isGliding()
                && !player.isFlying();
    }
}
