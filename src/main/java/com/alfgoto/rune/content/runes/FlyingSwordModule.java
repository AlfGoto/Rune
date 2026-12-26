package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.gameplay.combat.IgnoredMobs;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.RankValues;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.Activations;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.weapons.BladeOrbits;
import com.alfgoto.rune.gameplay.weapons.SwordBudget;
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
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.util.Vector;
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
 * <p>The flight ends when time is up, when the Rune is fired again, or when the sword leaves the main hand. The sword
 * then <b>parks</b> in the air under the feet ({@link ParkedSwords}): the player stops dead on it, the flight is off,
 * no fall damage. A click on it takes it back and <b>starts the cooldown</b> (recharge), so the Rune's own cooldown is
 * 0 and a second fire can end the flight. Death, quit, world change and plugin stop return the sword at once.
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
    /** The layer id of the short hold after parking (AttributeLayers). */
    static final String HOLD_ID = "flying_sword_hold";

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
        final WeaponCopy copy;
        long age;

        Flight(ItemDisplay display, boolean hadAllowFlight, boolean hadFlying, Clock clock, WeaponCopy copy) {
            this.display = display;
            this.copy = copy;
            this.hadAllowFlight = hadAllowFlight;
            this.hadFlying = hadFlying;
            this.clock = clock;
        }
    }

    private final Map<UUID, Flight> flights = new HashMap<>();
    /** Players who just ended a flight: their next fall damage is cancelled. */
    private final Set<UUID> noFall = new HashSet<>();
    /** Players held still for a moment after parking (ticks left): a sprinting player would run off the sword. */
    private final Map<UUID, Integer> holds = new HashMap<>();
    private @Nullable ParkedSwords parks;
    private @Nullable BladeOrbits orbits;
    private @Nullable SwordBudget budget;
    /** The orbit of each parked sword (Blade Orbit on the sword that flew): its copy and where it is parked. */
    private final Map<UUID, ParkedOrbit> parkedOrbits = new HashMap<>();

    private record ParkedOrbit(WeaponCopy copy, Location center) {}
    private @Nullable ActiveEffects effects;
    private @Nullable AttributeLayers layers;
    private double parkGap;
    private double partSize;
    private int holdTicks;
    private @Nullable Activations activations;
    private @Nullable WeaponCopies copies;
    private double recharge;
    private double lift;
    private float scale;
    private int trailInterval;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, HeartbeatModule.class, ActiveEffectsModule.class, WeaponsModule.class,
                BladeOrbitModule.class, SwordCombosModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.config();
        var rechargeConfig = config.runeNumber(ID, "recharge");
        var liftConfig = config.runeNumber(ID, "lift");
        var scaleConfig = config.runeNumber(ID, "scale");
        var trailConfig = config.runeNumber(ID, "trail-interval");
        var gapConfig = config.runeNumber(ID, "park-gap");
        var holdConfig = config.runeNumber(ID, "hold-seconds");
        var sizeConfig = config.runeNumber(ID, "part-size");
        String[] secondKeys = new String[MAX_RANK];
        for (int rank = 1; rank <= MAX_RANK; rank++) {
            secondKeys[rank - 1] = "seconds-" + rank;
        }
        boolean registered = RuneSpec.configured(ctx, ID)
                .rarity(Rarity.LEGENDARY)
                .fits(Set.of(Fit.SWORD_LIKE))
                .valueIsRank(MAX_RANK)
                .require(secondKeys)
                .require("recharge", "lift", "scale", "trail-interval", "park-gap", "hold-seconds", "part-size")
                .describe("recharge")
                .describe("duration", rank -> config.runeNumber(ID, "seconds-" + Math.max(1, Math.min(MAX_RANK, rank)))
                        .orElse(0))
                // The cooldown starts when the flight ends (this module), so a second fire can end it.
                .cooldown(RankValues.of(0, 0))
                .cooldownAtEnd()
                // A second use turns it off (no echo then). The echo waits for the end.
                .runningWhile(flights::containsKey)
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
        this.parkGap = gapConfig.getAsDouble();
        this.partSize = sizeConfig.getAsDouble();
        this.holdTicks = Math.max(0, (int) Math.round(holdConfig.getAsDouble() * 20));
        this.parks = new ParkedSwords(ctx.plugin());
        this.effects = ctx.get(ActiveEffects.class);
        this.orbits = ctx.get(BladeOrbits.class);
        this.budget = ctx.get(SwordBudget.class);
        this.layers = new AttributeLayers(ctx.plugin());
        ctx.listen(new Ender());
        ctx.get(Heartbeat.class).every(1, (player, effects) -> {
            // Common case first: nobody flying, nothing to do (one map lookup).
            UUID id = player.getUniqueId();
            if (!flights.containsKey(id) && !noFall.contains(id) && !holds.containsKey(id) && !parks.has(id)) {
                return;
            }
            tickParked(player);
            boolean holdsRune = Stacking.total(ID, effects.tool(player)) > 0;
            tick(player, holdsRune);
        });
    }

    @Override
    public void disable() {
        List.copyOf(flights.keySet()).forEach(id -> {
            Player player = Bukkit.getPlayer(id);
            if (player != null) {
                end(player, End.PLAIN);
            } else {
                Flight gone = flights.remove(id);
                if (gone != null) {
                    gone.display.remove();
                }
            }
        });
        // Plugin stop: every parked sword is removed (the sword itself never left the inventory).
        if (parks != null) {
            parks.owners().forEach(id -> {
                Player player = Bukkit.getPlayer(id);
                if (player != null) {
                    release(player);
                } else {
                    stopOrbit(id);
                    parks.remove(id);
                }
            });
        }
        List.copyOf(holds.keySet()).forEach(id -> {
            Player player = Bukkit.getPlayer(id);
            if (player != null) {
                clearHold(player);
            }
        });
        holds.clear();
        noFall.clear();
    }

    /** Flight ticks of {@code seconds} from the config: 0 (or less) = unlimited. */
    static int ticksOf(double seconds) {
        return seconds <= 0 ? UNLIMITED : Math.max(1, (int) Math.round(seconds * 20));
    }

    private Effect<RuneClickEvent> effect(RuneContext ctx) {
        this.activations = ctx.get(Activations.class);
        this.copies = ctx.get(WeaponCopies.class);
        return Effect.builder(ID, EffectTriggers.CLICK).does(click -> {
            Player player = click.player();
            if (flights.containsKey(player.getUniqueId())) {
                end(player, End.PARK); // fire again = the way to stop an unlimited flight
                return;
            }
            if (parks != null && parks.has(player.getUniqueId())) {
                return; // the sword is parked: take it back first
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
        Flight flight = new Flight(display, hadAllow, hadFlying, new Clock(ticks), copy);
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
            end(player, End.PARK);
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
        Transformation base = BladeOrbits.transformation(angle, scale);
        // The turn glides over one tick: restart the interpolation with each update.
        flight.display.setInterpolationDelay(0);
        flight.display.setTransformation(new Transformation(
                new Vector3f(0, (float) -seatDrop(height), 0),
                base.getLeftRotation(),
                base.getScale(),
                base.getRightRotation()));
    }

    /** How a flight ends: the sword parks in the air, or the end is plain (the owner is leaving or dead). */
    private enum End {
        PARK,
        PLAIN
    }

    /**
     * Ends the flight. {@link End#PARK}: the big copy stays under the feet (the sword stays in the inventory), the
     * player stops dead on it. Any problem makes it a plain end: copy gone, flight back as it was, and the recharge
     * starts at once.
     */
    private void end(Player player, End how) {
        Flight flight = flights.remove(player.getUniqueId());
        if (flight == null) {
            return;
        }
        boolean canPark = how == End.PARK
                && parks != null
                && !player.isDead()
                && flight.display.isValid()
                && !parks.has(player.getUniqueId());
        if (!canPark) {
            endPlain(player, flight);
            return;
        }
        park(player, flight);
    }

    private void park(Player player, Flight flight) {
        Location feet = player.getLocation();
        // The solid part is spawned first, then the player is put on it, then the flight goes off: no fall through.
        double angle = Double.isNaN(flight.lastAngle)
                ? Math.atan2(Math.cos(Math.toRadians(feet.getYaw())), -Math.sin(Math.toRadians(feet.getYaw())))
                : flight.lastAngle;
        parks.park(player, flight.display, feet, parkGap, scale, angle, partSize);
        parkedOrbits.put(
                player.getUniqueId(),
                new ParkedOrbit(flight.copy, ParkedSwords.surfaceLocation(feet, parkGap)));
        Location on = feet.clone(); // yaw and pitch stay
        on.setY(ParkedSwords.surfaceY(feet.getY(), parkGap) + 0.001);
        player.setVelocity(new Vector());
        player.teleport(on);
        player.setFlying(false);
        player.setAllowFlight(flight.hadAllowFlight);
        player.setVelocity(new Vector());
        player.setFallDistance(0);
        noFall.add(player.getUniqueId());
        startHold(player);
        EffectUsedEvent.fire(player, ID + "_hum", on, List.of(), 0);
    }

    private void endPlain(Player player, Flight flight) {
        flight.display.remove();
        player.setFlying(flight.hadFlying && flight.hadAllowFlight);
        player.setAllowFlight(flight.hadAllowFlight);
        player.setFallDistance(0);
        noFall.add(player.getUniqueId());
        if (activations != null) {
            activations.ended(player, ID, recharge);
        }
        EffectUsedEvent.fire(player, ID, player.getLocation(), List.of(), 0);
    }

    /**
     * Ends the parked state (a click, quit, world change, plugin stop, broken entities): the copy is gone, the player
     * falls (no fall damage) and the recharge starts. False when nothing was parked.
     */
    private boolean release(Player player) {
        stopOrbit(player.getUniqueId());
        if (parks == null || !parks.remove(player.getUniqueId())) {
            return false;
        }
        noFall.add(player.getUniqueId());
        if (activations != null) {
            activations.ended(player, ID, recharge);
        }
        EffectUsedEvent.fire(player, ID + "_hum", player.getLocation(), List.of(), 0);
        return true;
    }

    /** Left click: the flight and the parked state both stop at once (the player falls, the recharge starts). */
    private void stop(Player player) {
        Flight flight = flights.remove(player.getUniqueId());
        if (flight != null) {
            endPlain(player, flight);
        }
        clearHold(player);
        release(player);
    }

    /** Holds the player still for a moment (0 = no hold): a player still sprinting would run off the sword. */
    private void startHold(Player player) {
        if (holdTicks <= 0) {
            return;
        }
        holds.put(player.getUniqueId(), holdTicks);
        layers.set(player, Attribute.MOVEMENT_SPEED, HOLD_ID, -1, AttributeModifier.Operation.MULTIPLY_SCALAR_1);
    }

    private void clearHold(Player player) {
        holds.remove(player.getUniqueId());
        if (layers != null) {
            layers.clear(player, Attribute.MOVEMENT_SPEED, HOLD_ID);
        }
    }

    /** One tick of the parked state: the hold counts down, the platform stays still, a broken sword comes back. */
    private void tickParked(Player player) {
        UUID id = player.getUniqueId();
        Integer left = holds.get(id);
        if (left != null) {
            player.setVelocity(new Vector());
            if (left <= 1) {
                clearHold(player);
            } else {
                holds.put(id, left - 1);
            }
        }
        ParkedSwords.Parked entry = parks.of(id);
        if (entry == null) {
            return;
        }
        if (!ParkedSwords.intact(entry)) {
            release(player); // an entity is gone (chunk unload, a plugin): the parked state ends
        } else {
            ParkedSwords.align(entry);
            orbitParked(player);
        }
    }

    /**
     * The parked sword has its own Blade Orbit until it is taken back, whatever the player holds
     * (docs/jobs/combat-archery/sword-combos.md). The swords it may carry come from the shared cap.
     */
    private void orbitParked(Player player) {
        ParkedOrbit parked = parkedOrbits.get(player.getUniqueId());
        if (parked == null || orbits == null || budget == null) {
            return;
        }
        UUID key = BladeOrbits.key(player.getUniqueId(), "parked");
        int count = budget.grant(key, player.getUniqueId(), BladeOrbits.countOf(parked.copy()));
        orbits.update(key, player, parked.copy(), count, parked.center());
    }

    private void stopOrbit(UUID id) {
        if (parkedOrbits.remove(id) != null && orbits != null && budget != null) {
            UUID key = BladeOrbits.key(id, "parked");
            orbits.remove(key);
            budget.release(key);
        }
    }

    /** The flight goes with its owner (death, leaving, another world); the end of it leaves no fall damage. */
    private final class Ender implements Listener {
        @EventHandler
        public void onDeath(PlayerDeathEvent event) {
            Player player = event.getEntity();
            end(player, End.PLAIN);
            clearHold(player);
            noFall.remove(player.getUniqueId());
            release(player);
        }

        @EventHandler
        public void onQuit(PlayerQuitEvent event) {
            Player player = event.getPlayer();
            end(player, End.PLAIN);
            clearHold(player);
            noFall.remove(player.getUniqueId());
            stopOrbit(player.getUniqueId());
            parks.remove(player.getUniqueId());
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
            layers.clear(player, Attribute.MOVEMENT_SPEED, HOLD_ID);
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
            Player player = event.getPlayer();
            end(player, End.PLAIN);
            clearHold(player);
            stopOrbit(player.getUniqueId());
            parks.remove(player.getUniqueId());
        }

        /** Left click on the parked sword: its owner ends it. Nobody else can. Any other attack with the sword stops too. */
        @EventHandler(ignoreCancelled = true)
        public void onAttack(PrePlayerAttackEntityEvent event) {
            if (clicked(event.getPlayer(), event.getAttacked())) {
                event.setCancelled(true);
            } else if (holdsRune(event.getPlayer())) {
                stop(event.getPlayer());
            }
        }

        /** Left click in the air or on a block with the Flying Sword in hand: stops the flight and the parked state. */
        @EventHandler
        public void onLeftClick(PlayerInteractEvent event) {
            if (event.getAction() != Action.LEFT_CLICK_AIR && event.getAction() != Action.LEFT_CLICK_BLOCK) {
                return;
            }
            Player player = event.getPlayer();
            if (event.getHand() == EquipmentSlot.HAND && holdsRune(player)) {
                stop(player);
            }
        }

        private boolean holdsRune(Player player) {
            UUID id = player.getUniqueId();
            return (flights.containsKey(id) || parks.has(id)) && Stacking.total(ID, effects.tool(player)) > 0;
        }

        /** Right click on a part of the parked sword: its owner takes it back. */
        @EventHandler(ignoreCancelled = true)
        public void onInteract(PlayerInteractEntityEvent event) {
            if (parks.ownerOfPart(event.getRightClicked()) == null) {
                return;
            }
            event.setCancelled(true);
            if (event.getHand() == EquipmentSlot.HAND) {
                clicked(event.getPlayer(), event.getRightClicked());
            }
        }

        /** Nothing targets a part of the parked sword (iron golems attack any Enemy). */
        @EventHandler(ignoreCancelled = true)
        public void onTarget(EntityTargetEvent event) {
            if (event.getTarget() != null && IgnoredMobs.isIgnored(event.getTarget())) {
                event.setCancelled(true);
            }
        }

        /** Arrows and other shots pass through the parts: they are only a floor. */
        @EventHandler(ignoreCancelled = true)
        public void onShot(ProjectileHitEvent event) {
            if (event.getHitEntity() != null && IgnoredMobs.isIgnored(event.getHitEntity())) {
                event.setCancelled(true);
            }
        }

        /** True when {@code target} is a parked sword (the click is handled: the owner took it back). */
        private boolean clicked(Player player, Entity target) {
            UUID owner = parks.ownerOfPart(target);
            if (owner == null) {
                return false;
            }
            if (owner.equals(player.getUniqueId())) {
                release(player);
            }
            return true;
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
