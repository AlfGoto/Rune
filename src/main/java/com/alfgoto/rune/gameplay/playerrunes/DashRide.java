package com.alfgoto.rune.gameplay.playerrunes;

import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.foundations.input.Direction;
import com.alfgoto.rune.foundations.input.DoubleTapEvent;
import com.alfgoto.rune.foundations.input.JumpPressEvent;
import com.alfgoto.rune.gameplay.agility.Mounts;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import com.alfgoto.rune.gameplay.runes.Echoes;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.entity.Boat;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

/**
 * The Dash Rune in a boat and on a mount (docs/jobs/agility/dash-vehicles.md): Space gives a boat a turbo, a double
 * tap pushes a mount that way. Only the player who steers, and the same cooldown as the other Dashes.
 *
 * <p>The rider's game moves the vehicle, so the server's own velocity of it can't be trusted: the speed is measured
 * from its positions, tick by tick ({@link #tick}), so a Dash adds to the speed the vehicle already has.
 */
public final class DashRide implements Listener {

    /** The ids of the looks (presets), not effects of their own. */
    private static final String BOAT_LOOK = "dash_boat";

    private static final String MOUNT_LOOK = "dash_mount";

    /**
     * @param boatPush speed (blocks per tick) a Rank 1 turbo adds to a boat
     * @param boatPushes the turbo is given in this many small pushes
     * @param boatPushEvery ticks between two of them
     * @param mountPush speed a Rank 1 Dash adds to a mount; each further block of Dash adds what it adds on foot
     * @param mountLift upward speed of the mount's push (a small hop)
     * @param maxSpeed a vehicle that moved further than this in a tick was teleported: no speed
     */
    public record Settings(
            double boatPush,
            int boatPushes,
            int boatPushEvery,
            double mountPush,
            double mountLift,
            double maxSpeed) {

        /** The vehicle numbers of {@code runes.dash}. */
        public static Settings from(RuneConfig config) {
            return new Settings(
                    DashRune.Settings.number(config, "boat-push"),
                    Math.max(1, (int) DashRune.Settings.number(config, "boat-pushes")),
                    Math.max(1, (int) DashRune.Settings.number(config, "boat-push-every-ticks")),
                    DashRune.Settings.number(config, "mount-push"),
                    DashRune.Settings.number(config, "mount-lift"),
                    DashRune.Settings.number(config, "max-speed"));
        }
    }

    /** A turbo in progress: from the speed at the press to that speed plus {@code added}. */
    private static final class Turbo {
        final double from;
        final double added;
        int ticks;
        int pushes;

        Turbo(double from, double added) {
            this.from = from;
            this.added = added;
        }
    }

    /** What is known of the vehicle a player with a Dash steers. */
    private static final class Tracked {
        final Entity vehicle;
        Location last;
        Vector motion = new Vector();
        Turbo turbo;

        Tracked(Entity vehicle) {
            this.vehicle = vehicle;
            this.last = vehicle.getLocation();
        }
    }

    private final ActiveEffects effects;
    private final CooldownService cooldowns;
    private final DashRune.Settings dash;
    private final Settings settings;
    private final Echoes echoes;
    private final Map<UUID, Tracked> tracked = new HashMap<>();

    public DashRide(
            ActiveEffects effects,
            CooldownService cooldowns,
            DashRune.Settings dash,
            Settings settings,
            Echoes echoes) {
        this.echoes = echoes;
        this.effects = effects;
        this.cooldowns = cooldowns;
        this.dash = dash;
        this.settings = settings;
    }

    /** One tick: measures the speed of the vehicle and gives the next push of a turbo. */
    public void tick(Player player) {
        Entity vehicle = Mounts.vehicleOf(player);
        if (vehicle == null || effects.total(player, PlayerRuneIds.DASH) <= 0) {
            tracked.remove(player.getUniqueId());
            return;
        }
        Tracked ride = tracked.get(player.getUniqueId());
        if (ride == null || !ride.vehicle.equals(vehicle)) {
            tracked.put(player.getUniqueId(), new Tracked(vehicle));
            return;
        }
        Location now = vehicle.getLocation();
        Vector motion = now.toVector().subtract(ride.last.toVector());
        boolean teleported = !now.getWorld().equals(ride.last.getWorld()) || motion.length() > settings.maxSpeed();
        ride.motion = teleported ? new Vector() : motion;
        ride.last = now;
        Turbo turbo = ride.turbo;
        if (turbo != null && ++turbo.ticks % settings.boatPushEvery() == 0) {
            turbo.pushes++;
            double speed = turbo.from + turbo.added * turbo.pushes / settings.boatPushes();
            // The boat's own direction at each push, so the player can still steer.
            push(vehicle, Direction.FORWARD.heading(now.getYaw()), speed, ride.motion.getY());
            if (turbo.pushes >= settings.boatPushes()) {
                ride.turbo = null;
            }
        }
    }

    @EventHandler
    public void onJump(JumpPressEvent event) {
        Player player = event.player();
        if (event.where() != JumpPressEvent.Where.BOAT || event.sneakSeconds() > 0
                || !(Mounts.vehicleOf(player) instanceof Boat boat)) {
            return;
        }
        List<Stacking.Source> sources = effects.sources(player);
        // The same bonus as the gliding boost: 1 at Rank 1.
        double boost = dash.boost(sources);
        if (boost <= 0 || cooldowns.blocked(player, PlayerRuneIds.DASH, ItemStack.empty())) {
            return;
        }
        cooldown(player, sources);
        turbo(player, boat, boost);
        // The echo is a second turbo, once the first one is over, if the player still steers a boat.
        echoes.fired(
                player,
                () -> tracked.get(player.getUniqueId()) != null && tracked.get(player.getUniqueId()).turbo != null,
                () -> Mounts.vehicleOf(player) instanceof Boat now && turbo(player, now, boost));
    }

    /** The turbo itself, with no cooldown: the first use and its echo. */
    private boolean turbo(Player player, Boat boat, double boost) {
        Tracked ride = track(player, boat);
        Vector heading = Direction.FORWARD.heading(boat.getLocation().getYaw());
        ride.turbo = new Turbo(speedAlong(ride, heading), settings.boatPush() * boost);
        EffectUsedEvent.fire(player, BOAT_LOOK, boat.getLocation(), List.of(), 0);
        return true;
    }

    @EventHandler
    public void onDoubleTap(DoubleTapEvent event) {
        Player player = event.player();
        if (event.sneaking() || !(Mounts.vehicleOf(player) instanceof LivingEntity mount)) {
            return;
        }
        List<Stacking.Source> sources = effects.sources(player);
        double distance = Stacking.total(PlayerRuneIds.DASH, sources);
        if (distance <= 0 || cooldowns.blocked(player, PlayerRuneIds.DASH, ItemStack.empty())) {
            return;
        }
        cooldown(player, sources);
        mountPush(player, mount, event.direction(), distance);
        // The echo is a second push, if the player still rides a mount.
        echoes.fired(
                player,
                () -> Mounts.vehicleOf(player) instanceof LivingEntity now
                        && mountPush(player, now, event.direction(), distance));
    }

    /** The mount's push itself, with no cooldown: the first use and its echo. */
    private boolean mountPush(Player player, LivingEntity mount, Direction direction, double distance) {
        // The mount follows the rider's look.
        Vector heading = direction.heading(player.getLocation().getYaw());
        double added = settings.mountPush() + (distance - dash.base()) / dash.groundTravel();
        double speed = speedAlong(track(player, mount), heading) + Math.max(0, added);
        EffectUsedEvent.fire(player, MOUNT_LOOK, mount.getLocation(), List.of(), 0);
        push(mount, heading, speed, settings.mountLift());
        return true;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        tracked.remove(event.getPlayer().getUniqueId());
    }

    private void cooldown(Player player, List<Stacking.Source> sources) {
        cooldowns.start(player, PlayerRuneIds.DASH, dash.shortestCooldown(sources), dash.minCooldown());
    }

    private Tracked track(Player player, Entity vehicle) {
        Tracked ride = tracked.get(player.getUniqueId());
        if (ride == null || !ride.vehicle.equals(vehicle)) {
            ride = new Tracked(vehicle);
            tracked.put(player.getUniqueId(), ride);
        }
        return ride;
    }

    /** How fast the vehicle already goes towards {@code heading}; 0 when it goes the other way. */
    private static double speedAlong(Tracked ride, Vector heading) {
        return Math.max(0, ride.motion.getX() * heading.getX() + ride.motion.getZ() * heading.getZ());
    }

    private static void push(Entity vehicle, Vector heading, double speed, double up) {
        vehicle.setVelocity(heading.clone().multiply(speed).setY(up));
    }
}
