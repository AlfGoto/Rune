package com.alfgoto.rune.content.prototype;

import com.alfgoto.rune.command.Subcommand;
import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.foundations.input.Direction;
import com.alfgoto.rune.foundations.input.DoubleTapEvent;
import com.alfgoto.rune.foundations.input.JumpPressEvent;
import com.alfgoto.rune.foundations.input.KeyReaderModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.google.auto.service.AutoService;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier.Operation;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Boat;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Steerable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.util.Vector;

/**
 * THROWAWAY prototype for issue #954: never merge this. Can the server push a ridden boat or mount smoothly, and do
 * mount attributes feel right? No Rune, no cooldown, no lang files. Switch variants with
 * {@code /rune debug mountdash}.
 *
 * <p>The rider's game moves the vehicle, so the server's own velocity of it can't be trusted: the speed is measured
 * from the vehicle's positions, tick by tick.
 */
@AutoService(RuneModule.class)
public final class MountDashPrototypeModule implements RuneModule, Listener, Subcommand {

    /** Blocks per tick added to a boat. */
    private static final double BOAT_PUSH = 0.8;
    /** Blocks per tick added to a mount, and the small hop of the single push. */
    private static final double MOUNT_PUSH = 1.2;

    private static final double MOUNT_LIFT = 0.25;
    /** "many": this many pushes, this many ticks apart (half a second). */
    private static final int PUSHES = 5;

    private static final int PUSH_EVERY = 2;
    /** "speed": the movement speed bonus and how long it lasts. */
    private static final double SPEED_BOOST = 1.5;

    private static final int SPEED_TICKS = 30;
    private static final int STICK_TICKS = 60;

    private static final double MOON_GRAVITY = -0.5;
    private static final double STEP_HEIGHT = 2;
    private static final double SWIFT_BONUS = 0.5;

    private static final String BOOST_ID = "proto_mount_boost";
    private static final String MOON_ID = "proto_mount_moon";
    private static final String STEP_ID = "proto_mount_step";
    private static final String SWIFT_ID = "proto_mount_swift";

    private enum BoatVariant {
        ONE,
        MANY
    }

    private enum MountVariant {
        ONE,
        MANY,
        SPEED,
        STICK
    }

    /** What one player picked, and what is going on with their ride. */
    private static final class State {
        BoatVariant boat = BoatVariant.ONE;
        MountVariant mount = MountVariant.ONE;
        double power = 1;
        boolean moon;
        boolean step;
        boolean swift;

        Entity vehicle;
        Location last;
        Vector motion = new Vector();
        int tick;

        /** Ticks left of the running dash; no new one until 0. */
        int busy;
        /** Pushes left of a "many" dash, its speed at the start and its total push. */
        int pushes;

        double from;
        double added;
        /** Ticks left of the speed boost. */
        int speedTicks;
    }

    private final Map<UUID, State> states = new HashMap<>();
    private AttributeLayers layers;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(KeyReaderModule.class, HeartbeatModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        layers = new AttributeLayers(ctx.plugin());
        ctx.listen(this);
        ctx.debug(this);
        ctx.get(Heartbeat.class).every(1, (player, effects) -> beat(player));
    }

    @Override
    public void disable() {
        states.values().forEach(this::leave);
        states.clear();
    }

    private State state(Player player) {
        return states.computeIfAbsent(player.getUniqueId(), id -> new State());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        State state = states.remove(event.getPlayer().getUniqueId());
        if (state != null) {
            leave(state);
        }
    }

    @EventHandler
    public void onJump(JumpPressEvent event) {
        Player player = event.player();
        if (event.where() != JumpPressEvent.Where.BOAT || !(player.getVehicle() instanceof Boat boat)
                || !steers(player, boat)) {
            return;
        }
        State state = state(player);
        if (state.busy > 0) {
            return;
        }
        follow(state, boat);
        double push = BOAT_PUSH * state.power;
        if (state.boat == BoatVariant.ONE) {
            push(boat, boat.getLocation().getYaw(), flatSpeed(state) + push, state.motion.getY());
            state.busy = 20;
        } else {
            ramp(state, push);
        }
        show(player, boat, "boat " + name(state.boat));
    }

    @EventHandler
    public void onDoubleTap(DoubleTapEvent event) {
        Player player = event.player();
        if (event.direction() != Direction.FORWARD
                || !(player.getVehicle() instanceof LivingEntity mount)
                || !steers(player, mount)) {
            return;
        }
        State state = state(player);
        if (state.busy > 0) {
            return;
        }
        follow(state, mount);
        double push = MOUNT_PUSH * state.power;
        switch (state.mount) {
            case ONE -> {
                push(mount, player.getLocation().getYaw(), flatSpeed(state) + push, MOUNT_LIFT);
                state.busy = 20;
            }
            case MANY -> ramp(state, push);
            case SPEED -> {
                layers.set(mount, Attribute.MOVEMENT_SPEED, BOOST_ID, SPEED_BOOST * state.power,
                        Operation.MULTIPLY_SCALAR_1);
                state.speedTicks = SPEED_TICKS;
                state.busy = SPEED_TICKS;
            }
            case STICK -> {
                if (!(mount instanceof Steerable steerable)) {
                    player.sendMessage(Component.text("[mountdash] stick only works on a pig or a strider"));
                    return;
                }
                // The vanilla boost of the carrot / warped fungus on a stick: the client knows it.
                steerable.setBoostTicks((int) Math.max(1, STICK_TICKS * state.power));
                steerable.setCurrentBoostTicks(0);
                state.busy = STICK_TICKS;
            }
        }
        show(player, mount, "mount " + name(state.mount));
    }

    /** One tick: measures the speed, runs the dash in progress and keeps the mount attributes. */
    private void beat(Player player) {
        State state = states.get(player.getUniqueId());
        Entity vehicle = player.getVehicle();
        if (vehicle == null || !steers(player, vehicle)) {
            if (state != null) {
                leave(state);
            }
            return;
        }
        if (state == null) {
            state = state(player);
        }
        follow(state, vehicle);
        Location now = vehicle.getLocation();
        state.motion = now.toVector().subtract(state.last.toVector());
        state.last = now;
        state.tick++;
        if (state.busy > 0) {
            state.busy--;
        }
        if (state.pushes > 0 && state.tick % PUSH_EVERY == 0) {
            state.pushes--;
            double speed = state.from + state.added * (PUSHES - state.pushes) / PUSHES;
            float yaw = vehicle instanceof Boat ? now.getYaw() : player.getLocation().getYaw();
            push(vehicle, yaw, speed, state.motion.getY());
        }
        if (vehicle instanceof LivingEntity mount) {
            attributes(state, mount);
        }
        if (state.tick % 5 == 0) {
            player.sendActionBar(Component.text(
                    String.format(Locale.ROOT, "Speed: %.1f blocks/s", flatSpeed(state) * 20)));
        }
    }

    private void attributes(State state, LivingEntity mount) {
        if (state.speedTicks > 0 && --state.speedTicks == 0) {
            layers.clear(mount, Attribute.MOVEMENT_SPEED, BOOST_ID);
        }
        layers.set(mount, Attribute.GRAVITY, MOON_ID, state.moon ? MOON_GRAVITY : 0, Operation.MULTIPLY_SCALAR_1);
        layers.set(mount, Attribute.MOVEMENT_SPEED, SWIFT_ID, state.swift ? SWIFT_BONUS : 0,
                Operation.MULTIPLY_SCALAR_1);
        if (state.step) {
            layers.raiseTo(mount, Attribute.STEP_HEIGHT, STEP_ID, STEP_HEIGHT);
        } else {
            layers.clear(mount, Attribute.STEP_HEIGHT, STEP_ID);
        }
    }

    /** Starts tracking {@code vehicle} when it is not the one already tracked. */
    private void follow(State state, Entity vehicle) {
        if (!vehicle.equals(state.vehicle)) {
            leave(state);
            state.vehicle = vehicle;
            state.last = vehicle.getLocation();
        }
    }

    /** The player is off their mount: it goes back to normal. */
    private void leave(State state) {
        if (state.vehicle instanceof LivingEntity mount) {
            layers.clear(mount, Attribute.MOVEMENT_SPEED, BOOST_ID);
            layers.clear(mount, Attribute.MOVEMENT_SPEED, SWIFT_ID);
            layers.clear(mount, Attribute.GRAVITY, MOON_ID);
            layers.clear(mount, Attribute.STEP_HEIGHT, STEP_ID);
        }
        state.vehicle = null;
        state.motion = new Vector();
        state.busy = 0;
        state.pushes = 0;
        state.speedTicks = 0;
    }

    private static void ramp(State state, double push) {
        state.from = flatSpeed(state);
        state.added = push;
        state.pushes = PUSHES;
        state.busy = 20;
    }

    private static void push(Entity vehicle, float yaw, double speed, double y) {
        vehicle.setVelocity(Direction.FORWARD.heading(yaw).multiply(speed).setY(y));
    }

    private static double flatSpeed(State state) {
        return Math.hypot(state.motion.getX(), state.motion.getZ());
    }

    private static boolean steers(Player player, Entity vehicle) {
        List<Entity> passengers = vehicle.getPassengers();
        return !passengers.isEmpty() && passengers.getFirst().equals(player);
    }

    private static void show(Player player, Entity vehicle, String variant) {
        Location at = vehicle.getLocation();
        at.getWorld().spawnParticle(Particle.CLOUD, at, 20, 0.5, 0.3, 0.5, 0.05);
        at.getWorld().playSound(at, Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 1, 1);
        player.sendMessage(Component.text("[mountdash] " + variant));
    }

    private static String name(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String name() {
        return "mountdash";
    }

    @Override
    public void execute(CommandSender sender, List<String> args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Players only"));
            return;
        }
        State state = state(player);
        String first = args.isEmpty() ? "" : args.getFirst();
        String second = args.size() < 2 ? "" : args.get(1).toUpperCase(Locale.ROOT);
        try {
            switch (first) {
                case "boat" -> state.boat = BoatVariant.valueOf(second);
                case "mount" -> state.mount = MountVariant.valueOf(second);
                case "moon" -> state.moon = !state.moon;
                case "step" -> state.step = !state.step;
                case "swift" -> state.swift = !state.swift;
                case "power" -> state.power = Math.clamp(Double.parseDouble(second), 0.1, 5);
                case "" -> {}
                default -> throw new IllegalArgumentException(first);
            }
        } catch (IllegalArgumentException e) {
            player.sendMessage(Component.text("boat one|many, mount one|many|speed|stick, moon, step, swift, power <n>"));
            return;
        }
        player.sendMessage(Component.text("[mountdash] boat=" + name(state.boat)
                + " mount=" + name(state.mount)
                + " power=" + state.power
                + " moon=" + onOff(state.moon)
                + " step=" + onOff(state.step)
                + " swift=" + onOff(state.swift)));
    }

    private static String onOff(boolean on) {
        return on ? "on" : "off";
    }

    @Override
    public List<String> complete(CommandSender sender, List<String> args) {
        if (args.size() <= 1) {
            return List.of("boat", "mount", "moon", "step", "swift", "power");
        }
        return switch (args.getFirst()) {
            case "boat" -> List.of("one", "many");
            case "mount" -> List.of("one", "many", "speed", "stick");
            default -> List.of();
        };
    }
}
