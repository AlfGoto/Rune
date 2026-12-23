package com.alfgoto.rune.gameplay.agility;

import com.alfgoto.rune.gameplay.jobs.MovementMode;
import java.util.UUID;
import org.bukkit.GameMode;
import org.bukkit.Input;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * What one moving player is doing at one instant: where they are and which movement keys they hold. Plain data, so
 * {@link MovementTracker} needs no server.
 *
 * <p>In a boat the yaw is the boat's and only forward and backward are kept: that is how a boat is rowed.
 *
 * @param swimming in water and not wading: swimming, or afloat
 * @param settled standing on the ground, in water, climbing, riding or gliding: a push can be over
 * @param ride null on foot
 */
record MovementSample(
        UUID world,
        double x,
        double y,
        double z,
        float yaw,
        Keys keys,
        boolean climbing,
        boolean swimming,
        boolean settled,
        @Nullable Ride ride) {

    /** The movement keys held down. */
    record Keys(boolean forward, boolean backward, boolean left, boolean right, boolean jump, boolean sneak) {
        boolean any() {
            return forward || backward || left || right || jump || sneak;
        }
    }

    /** A sample on foot. */
    MovementSample(
            UUID world,
            double x,
            double y,
            double z,
            float yaw,
            Keys keys,
            boolean climbing,
            boolean swimming,
            boolean settled) {
        this(world, x, y, z, yaw, keys, climbing, swimming, settled, null);
    }

    /**
     * The sample of {@code player}, or null when they earn nothing (Creative, Spectator, dead, a passenger, a minecart,
     * a mount they cannot steer).
     *
     * @param onWall the player holds a wall (Wall Climb): off the ground, that is climbing
     */
    static @Nullable MovementSample of(Player player, boolean onWall) {
        GameMode mode = player.getGameMode();
        if ((mode != GameMode.SURVIVAL && mode != GameMode.ADVENTURE) || player.isDead()) {
            return null;
        }
        Entity vehicle = player.getVehicle();
        if (vehicle != null) {
            Ride ride = Ride.of(player, vehicle);
            return ride == null ? null : riding(player, ride, vehicle.getLocation());
        }
        if (player.isGliding()) {
            return riding(player, Ride.GLIDE, player.getLocation());
        }
        Location at = player.getLocation();
        boolean inWater = player.isInWater();
        boolean onGround = player.isOnGround();
        boolean climbing = player.isClimbing() || (onWall && !onGround);
        return new MovementSample(
                at.getWorld().getUID(),
                at.getX(),
                at.getY(),
                at.getZ(),
                at.getYaw(),
                keys(player.getCurrentInput()),
                climbing,
                player.isSwimming() || (inWater && !onGround),
                climbing || inWater || onGround);
    }

    private static MovementSample riding(Player player, Ride ride, Location at) {
        Keys keys = keys(player.getCurrentInput());
        float yaw = player.getLocation().getYaw();
        if (ride.mode() == MovementMode.BOAT) {
            keys = new Keys(keys.forward(), keys.backward(), false, false, false, false);
            yaw = at.getYaw();
        }
        return new MovementSample(
                at.getWorld().getUID(), at.getX(), at.getY(), at.getZ(), yaw, keys, false, false, true, ride);
    }

    private static Keys keys(Input input) {
        return new Keys(
                input.isForward(),
                input.isBackward(),
                input.isLeft(),
                input.isRight(),
                input.isJump(),
                input.isSneak());
    }
}
