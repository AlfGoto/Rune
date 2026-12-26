package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.playerrunes.DoubleJump;
import com.alfgoto.rune.gameplay.playerrunes.Launches;
import com.alfgoto.rune.gameplay.runes.Activation;
import com.alfgoto.rune.gameplay.runes.Activations;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import net.kyori.adventure.text.Component;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.util.Vector;

/**
 * Take-off (docs/jobs/agility.md): opening the wings launches the player straight up, once until landing.
 *
 * <p>The trigger is the wings opening ({@link EntityToggleGlideEvent}), which is a press of Space in the air. Double
 * Jump cancels that event while a jump is left, so this listener runs after it and one press does one thing.
 *
 * <p>Gliding changes gravity with the look direction, so one push would give a different height each time. Instead
 * {@link #tick} (every tick) pushes the player up until the height is reached.
 */
final class TakeOffListener implements Listener {

    static final String ID = "take_off";
    /** Look preset of the flames that follow the climb. The launch look is {@link #ID}. */
    static final String TRAIL_ID = "take_off_trail";

    /** Ticks without going up before the climb is given up (a ceiling). Room for a high ping. */
    static final int STALL_TICKS = 20;
    /** Ticks after the launch during which landing does not count (the client may still say "on ground"). */
    static final int LAND_DELAY_TICKS = 6;
    /** The share of the blocks left that is climbed in one tick, so the climb slows down near the top. */
    private static final double SLOW_DOWN = 0.15;
    /** The slowest climb, in blocks per tick: above the gravity of a fall. */
    private static final double MIN_SPEED = 0.3;
    /** Close enough to the top, in blocks. */
    private static final double DONE = 0.5;

    private static final class Flight {
        final World world;
        final double top;
        double highestY;
        int stalled;
        int ticks;

        Flight(World world, double fromY, double height) {
            this.world = world;
            this.top = fromY + height;
            this.highestY = fromY;
        }
    }

    private final ToDoubleFunction<Player> height;
    private final double speed;
    private final Predicate<Player> wings;
    private final Launches launches;
    private final Activations activations;
    /** The players who took off and have not landed yet. */
    private final Map<UUID, Flight> flights = new HashMap<>();

    /**
     * @param height the stacked Take-off value of a player, in blocks (0 without the Rune)
     * @param speed the fastest climb, in blocks per tick
     * @param wings whether a player has wings (the Elytra Rune)
     * @param launches told while the player climbs
     */
    TakeOffListener(
            ToDoubleFunction<Player> height,
            double speed,
            Predicate<Player> wings,
            Launches launches,
            Activations activations) {
        this.activations = activations;
        this.height = height;
        this.speed = speed;
        this.wings = wings;
        this.launches = launches;
    }

    /** True from the take-off until the player lands. */
    boolean tookOff(Player player) {
        return flights.containsKey(player.getUniqueId());
    }

    /** After Double Jump, which cancels the wings while a jump is left. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onGlide(EntityToggleGlideEvent event) {
        if (!event.isGliding() || !(event.getEntity() instanceof Player player) || tookOff(player)
                || !wings.test(player)) {
            return;
        }
        double blocks = height.applyAsDouble(player);
        if (blocks <= 0) {
            return;
        }
        // No cooldown. The echo is the same climb, once the first is over, if the player still glides.
        Activation use = Activation.of(
                        ID, Component.translatable("rune.item.take_off", "Take-off"), 0, () -> launch(player, blocks))
                .withAgain(() -> player.isGliding() && launch(player, blocks))
                .withStillRunning(() -> launches.climbing(player));
        activations.use(player, new Activations.Input(Activations.Input.Kind.SPACE, null), List.of(use));
    }

    /** The climb itself: the first use and its echo. */
    private boolean launch(Player player, double blocks) {
        var from = player.getLocation();
        flights.put(player.getUniqueId(), new Flight(from.getWorld(), from.getY(), blocks));
        launches.start(player);
        player.setFallDistance(0);
        push(player, blocks);
        EffectUsedEvent.fire(player, ID, from, List.of(), blocks);
        return true;
    }

    /** One tick: keeps the player climbing, then waits for the landing. */
    void tick(Player player) {
        Flight flight = flights.get(player.getUniqueId());
        if (flight == null) {
            return;
        }
        flight.ticks++;
        if (launches.climbing(player)) {
            climb(player, flight);
        } else if (flight.ticks >= LAND_DELAY_TICKS && player.isOnGround() && DoubleJump.standsOnSolid(player)) {
            flights.remove(player.getUniqueId());
        }
    }

    private void climb(Player player, Flight flight) {
        var at = player.getLocation();
        if (player.isDead() || !player.isGliding() || at.getWorld() != flight.world) {
            launches.end(player);
            return;
        }
        if (at.getY() > flight.highestY + 0.01) {
            flight.highestY = at.getY();
            flight.stalled = 0;
        } else {
            flight.stalled++;
        }
        double left = flight.top - at.getY();
        if (left <= DONE || flight.stalled > STALL_TICKS) {
            // Stop here: the speed left would carry a glider much higher.
            launches.end(player);
            player.setVelocity(new Vector());
            return;
        }
        push(player, left);
        if (flight.ticks % 2 == 0) {
            EffectUsedEvent.fire(player, TRAIL_ID, at, List.of(), 0);
        }
    }

    private void push(Player player, double left) {
        player.setVelocity(new Vector(0, Math.min(speed, Math.max(MIN_SPEED, left * SLOW_DOWN)), 0));
    }

    /** A teleport ends the climb. It is not a landing. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        launches.end(event.getPlayer());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        flights.remove(event.getEntity().getUniqueId());
        launches.end(event.getEntity());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        flights.remove(event.getPlayer().getUniqueId());
        launches.end(event.getPlayer());
    }
}
