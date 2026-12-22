package com.alfgoto.rune.gameplay.agility;

import java.util.UUID;
import org.bukkit.GameMode;
import org.bukkit.Input;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * What one player on foot is doing at one instant: where they are and which movement keys they hold. Plain data, so
 * {@link MovementTracker} needs no server.
 *
 * @param swimming in water and not wading: swimming, or afloat
 * @param settled standing on the ground, in water or climbing: a push can be over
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
        boolean settled) {

    /** The movement keys held down. */
    record Keys(boolean forward, boolean backward, boolean left, boolean right, boolean jump, boolean sneak) {
        boolean any() {
            return forward || backward || left || right || jump || sneak;
        }
    }

    /**
     * The sample of {@code player}, or null when they are not on foot (dead, in a boat, on a mount, gliding) or earn
     * nothing (Creative, Spectator).
     */
    static @Nullable MovementSample of(Player player) {
        GameMode mode = player.getGameMode();
        if ((mode != GameMode.SURVIVAL && mode != GameMode.ADVENTURE)
                || player.isDead()
                || player.isInsideVehicle()
                || player.isGliding()) {
            return null;
        }
        Location at = player.getLocation();
        Input input = player.getCurrentInput();
        boolean climbing = player.isClimbing();
        boolean inWater = player.isInWater();
        boolean onGround = player.isOnGround();
        return new MovementSample(
                at.getWorld().getUID(),
                at.getX(),
                at.getY(),
                at.getZ(),
                at.getYaw(),
                new Keys(
                        input.isForward(),
                        input.isBackward(),
                        input.isLeft(),
                        input.isRight(),
                        input.isJump(),
                        input.isSneak()),
                climbing,
                player.isSwimming() || (inWater && !onGround),
                climbing || inWater || onGround);
    }
}
