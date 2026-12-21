package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.RankValues;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponCopy;
import com.alfgoto.rune.gameplay.weapons.WeaponsModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.util.Transformation;
import org.jspecify.annotations.Nullable;
import org.joml.Vector3f;

/**
 * Flying Sword (docs/jobs/combat-archery.md): Legendary Active Rune, sword-like, Max Rank 5. Firing it gives creative
 * flight at once, the player standing on a big copy of the sword ({@link ItemDisplay} of the sword's own model).
 * Flight time by Rank 5 / 10 / 20 / 60 s / unlimited (config {@code seconds-<rank>}, 0 = unlimited).
 *
 * <p>The flight ends when time is up, when the Rune is fired again, or when the sword leaves the main hand. For now
 * the end is temporary: flight off, the copy gone, no fall damage from that fall (the parked sword comes later). The
 * cooldown (recharge) starts at the end, so the Rune's own cooldown is 0 and a second fire can end the flight.
 * One {@link Heartbeat} beat per tick counts the time and moves the copy. Numbers: config {@code runes.flying_sword}.
 */
@AutoService(RuneModule.class)
public final class FlyingSwordModule implements RuneModule {

    static final String ID = "flying_sword";
    static final int MAX_RANK = 5;
    /** The flight time of an unlimited flight: it never counts down. */
    static final int UNLIMITED = -1;
    /** The gap between the feet and the sword. */
    static final double GAP = 0.05;

    /** The time of one flight. Pure, so it is tested without a server. */
    static final class Clock {
        private int ticksLeft;

        Clock(int ticks) {
            this.ticksLeft = ticks;
        }

        /** Counts one tick. True when the flight is over; an unlimited one never is. */
        boolean tick() {
            if (ticksLeft == UNLIMITED) {
                return false;
            }
            ticksLeft--;
            return ticksLeft <= 0;
        }
    }

    /** A flight in progress: the copy under the feet, the time, and the flight the player had before. */
    private static final class Flight {
        final ItemDisplay display;
        /** The last turn and height sent to the display: nothing is sent when they did not change. */
        double lastAngle = Double.NaN;
        double lastHeight = Double.NaN;
        final boolean hadAllowFlight;
        final boolean hadFlying;
        final Clock clock;
        long age;

        Flight(ItemDisplay display, boolean hadAllowFlight, boolean hadFlying, Clock clock) {
            this.display = display;
            this.hadAllowFlight = hadAllowFlight;
            this.hadFlying = hadFlying;
            this.clock = clock;
        }
    }

    private final Map<UUID, Flight> flights = new HashMap<>();
    /** Players who just ended a flight: their next fall damage is cancelled. */
    private final Set<UUID> noFall = new HashSet<>();
    private @Nullable CooldownService cooldowns;
    private @Nullable WeaponCopies copies;
    private double recharge;
    private double lift;
    private float scale;
    private int trailInterval;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, HeartbeatModule.class, WeaponsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.config();
        var rechargeConfig = config.runeNumber(ID, "recharge");
        var liftConfig = config.runeNumber(ID, "lift");
        var scaleConfig = config.runeNumber(ID, "scale");
        var trailConfig = config.runeNumber(ID, "trail-interval");
        String[] secondKeys = new String[MAX_RANK];
        for (int rank = 1; rank <= MAX_RANK; rank++) {
            secondKeys[rank - 1] = "seconds-" + rank;
        }
        boolean registered = RuneSpec.configured(ctx, ID)
                .rarity(Rarity.LEGENDARY)
                .fits(Set.of(Fit.SWORD_LIKE))
                .valueIsRank(MAX_RANK)
                .require(secondKeys)
                .require("recharge", "lift", "scale", "trail-interval")
                .describe("recharge")
                .describe("duration", rank -> config.runeNumber(ID, "seconds-" + Math.max(1, Math.min(MAX_RANK, rank)))
                        .orElse(0))
                // The cooldown starts when the flight ends (this module), so a second fire can end it.
                .cooldown(RankValues.of(0, 0))
                .active(() -> effect(ctx))
                .register()
                // The last Rank is unlimited: it has no duration to show.
                .map(rune -> rune.withToggleDescription(MAX_RANK))
                .isPresent();
        if (!registered) {
            return;
        }
        this.recharge = rechargeConfig.getAsDouble();
        this.lift = liftConfig.getAsDouble();
        this.scale = (float) scaleConfig.getAsDouble();
        this.trailInterval = Math.max(1, (int) trailConfig.getAsDouble());
        ctx.listen(new Ender());
        ctx.get(Heartbeat.class).every(1, (player, effects) -> {
            // Common case first: nobody flying, nothing to do (one map lookup).
            if (!flights.containsKey(player.getUniqueId()) && !noFall.contains(player.getUniqueId())) {
                return;
            }
            boolean holdsRune = Stacking.total(ID, effects.tool(player)) > 0;
            tick(player, holdsRune);
        });
    }

    @Override
    public void disable() {
        List.copyOf(flights.keySet()).forEach(id -> {
            Player player = Bukkit.getPlayer(id);
            if (player != null) {
                end(player);
            } else {
                Flight gone = flights.remove(id);
                if (gone != null) {
                    gone.display.remove();
                }
            }
        });
        noFall.clear();
    }

    /** Flight ticks of {@code seconds} from the config: 0 (or less) = unlimited. */
    static int ticksOf(double seconds) {
        return seconds <= 0 ? UNLIMITED : Math.max(1, (int) Math.round(seconds * 20));
    }

    private Effect<RuneClickEvent> effect(RuneContext ctx) {
        this.cooldowns = ctx.get(CooldownService.class);
        this.copies = ctx.get(WeaponCopies.class);
        return Effect.builder(ID, EffectTriggers.CLICK).does(click -> {
            Player player = click.player();
            if (flights.containsKey(player.getUniqueId())) {
                end(player); // fire again = the way to stop an unlimited flight
                return;
            }
            copies.copyOf(player, click.event().item()).filter(WeaponCopy::swordLike).ifPresent(copy -> {
                int rank = Math.min(MAX_RANK, click.rank());
                double seconds = ctx.config().runeNumber(ID, "seconds-" + rank).orElse(0);
                start(player, copy, ticksOf(seconds));
            });
        });
    }

    private void start(Player player, WeaponCopy copy, int ticks) {
        boolean hadAllow = player.getAllowFlight();
        boolean hadFlying = player.isFlying();
        Location feet = player.getLocation();
        // A small push up so the player lifts off the ground (only when there is room above).
        if (lift > 0 && !feet.getWorld().hasCollisionsIn(player.getBoundingBox().shift(0, lift, 0))) {
            feet = feet.clone().add(0, lift, 0);
            player.teleport(feet);
        }
        ItemDisplay display = spawnDisplay(upright(feet), copy);
        // The sword rides the player: the client places it every frame, so it never lags (mounted after the lift).
        player.addPassenger(display);
        player.setAllowFlight(true);
        player.setFlying(true);
        player.setFallDistance(0);
        noFall.remove(player.getUniqueId());
        Flight flight = new Flight(display, hadAllow, hadFlying, new Clock(ticks));
        flights.put(player.getUniqueId(), flight);
        follow(player, flight);
        EffectUsedEvent.fire(player, ID, feet, List.of(), 0);
    }

    /**
     * A spot with the yaw and pitch at 0. The display's own rotation adds to its transformation, so it must stay 0:
     * only the transformation turns the sword (flat, following the yaw, never the pitch).
     */
    static Location upright(Location at) {
        Location flat = at.clone();
        flat.setYaw(0);
        flat.setPitch(0);
        return flat;
    }

    /** The direction the blade points to (x, z) for a given yaw in degrees, read from the transformation. */
    static Vector3f bladeDirection(float yawDegrees, float scale) {
        double yaw = Math.toRadians(yawDegrees);
        Transformation t = BladeOrbitModule.transformation(Math.atan2(Math.cos(yaw), -Math.sin(yaw)), scale);
        // The sprite's blade points up-right in its plane: the diagonal (1, 1, 0) of the item.
        return new Vector3f(1, 1, 0).normalize().rotate(t.getLeftRotation());
    }

    private ItemDisplay spawnDisplay(Location at, WeaponCopy copy) {
        return at.getWorld().spawn(at, ItemDisplay.class, shown -> {
            shown.setPersistent(false);
            shown.setItemStack(copy.weapon());
            shown.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            // A passenger has no position to glide: only the turn is smoothed, over one tick.
            shown.setInterpolationDuration(1);
            shown.setInterpolationDelay(0);
        });
    }

    /** One tick for one player: count the time, check the sword is still held, move the copy, leave the trail. */
    private void tick(Player player, boolean holdsRune) {
        UUID id = player.getUniqueId();
        Flight flight = flights.get(id);
        if (flight == null) {
            if (noFall.contains(id) && player.isOnGround()) {
                noFall.remove(id);
            }
            return;
        }
        flight.age++;
        if (!holdsRune || player.isDead() || !flight.display.isValid() || flight.clock.tick()) {
            end(player);
            return;
        }
        // Landing on a block ends vanilla flight: keep flying (sneak goes down).
        if (!player.isFlying()) {
            player.setFlying(true);
        }
        remount(player, flight);
        follow(player, flight);
        if (flight.age % trailInterval == 0) {
            EffectUsedEvent.fire(player, ID + "_trail", player.getLocation(), List.of(), 0);
        }
    }

    /** A teleport or a dismount drops the passenger: bring the copy back on the player, the flight goes on. */
    private void remount(Player player, Flight flight) {
        if (!player.equals(flight.display.getVehicle())) {
            flight.display.teleport(upright(player.getLocation()));
            player.addPassenger(flight.display);
            flight.lastAngle = Double.NaN;
        }
    }

    /**
     * How far the copy sits below its mount point (the top of the player): the player's current height plus the gap,
     * so the sword is under the feet at any size (Growth, Shrink, Worm Form) and any pose.
     */
    static double seatDrop(double playerHeight) {
        return playerHeight + GAP;
    }

    /**
     * The big sword lies flat under the feet, its blade pointing where the player looks. The client moves the
     * passenger itself: only the turn and the drop are sent, and only when they changed.
     */
    private void follow(Player player, Flight flight) {
        double yaw = Math.toRadians(player.getLocation().getYaw());
        // The blade points to the player's forward direction (-sin yaw, cos yaw): BladeOrbit's flat sword, turned.
        double angle = Math.atan2(Math.cos(yaw), -Math.sin(yaw));
        double height = player.getHeight();
        if (angle == flight.lastAngle && height == flight.lastHeight) {
            return;
        }
        flight.lastAngle = angle;
        flight.lastHeight = height;
        // The turn pivots on the display's own origin = the player's axis, so it never swings out from the feet.
        Transformation base = BladeOrbitModule.transformation(angle, scale);
        // The turn glides over one tick: restart the interpolation with each update.
        flight.display.setInterpolationDelay(0);
        flight.display.setTransformation(new Transformation(
                new Vector3f(0, (float) -seatDrop(height), 0),
                base.getLeftRotation(),
                base.getScale(),
                base.getRightRotation()));
    }

    /** Ends the flight: copy gone, flight back as it was, no fall damage, recharge starts now (the real end). */
    private void end(Player player) {
        Flight flight = flights.remove(player.getUniqueId());
        if (flight == null) {
            return;
        }
        flight.display.remove();
        player.setFlying(flight.hadFlying && flight.hadAllowFlight);
        player.setAllowFlight(flight.hadAllowFlight);
        player.setFallDistance(0);
        noFall.add(player.getUniqueId());
        if (cooldowns != null) {
            cooldowns.start(player, ID, recharge);
        }
        EffectUsedEvent.fire(player, ID, player.getLocation(), List.of(), 0);
    }

    /** The flight goes with its owner (death, leaving, another world); the end of it leaves no fall damage. */
    private final class Ender implements Listener {
        @EventHandler
        public void onDeath(PlayerDeathEvent event) {
            end(event.getEntity());
            noFall.remove(event.getEntity().getUniqueId());
        }

        @EventHandler
        public void onQuit(PlayerQuitEvent event) {
            end(event.getPlayer());
            noFall.remove(event.getPlayer().getUniqueId());
        }

        /** A crash mid-flight can save the flight on the player: clear it (Double Jump grants it again). */
        @EventHandler
        public void onJoin(PlayerJoinEvent event) {
            Player player = event.getPlayer();
            GameMode mode = player.getGameMode();
            if ((mode == GameMode.SURVIVAL || mode == GameMode.ADVENTURE) && !flights.containsKey(player.getUniqueId())) {
                player.setFlying(false);
                player.setAllowFlight(false);
            }
        }

        /** A passenger can block a teleport (dimension change): take the copy off first, the next tick mounts it. */
        @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
        public void onTeleport(PlayerTeleportEvent event) {
            Flight flight = flights.get(event.getPlayer().getUniqueId());
            if (flight != null && flight.display.isValid()) {
                flight.display.leaveVehicle();
            }
        }

        @EventHandler
        public void onWorldChange(PlayerChangedWorldEvent event) {
            end(event.getPlayer());
        }

        /** Double-tapping jump would switch flight off: the flight stays on until it ends. */
        @EventHandler(ignoreCancelled = true)
        public void onToggleFlight(PlayerToggleFlightEvent event) {
            if (!event.isFlying() && flights.containsKey(event.getPlayer().getUniqueId())) {
                event.setCancelled(true);
            }
        }

        /** The fall after the flight ends hurts nobody. */
        @EventHandler(ignoreCancelled = true)
        public void onFall(EntityDamageEvent event) {
            if (event.getCause() == EntityDamageEvent.DamageCause.FALL
                    && event.getEntity() instanceof Player player
                    && noFall.remove(player.getUniqueId())) {
                event.setCancelled(true);
            }
        }
    }
}
