package com.alfgoto.rune.gameplay.agility;

import com.alfgoto.rune.gameplay.jobs.MovementMode;
import java.util.Optional;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/**
 * The boat or mount a player steers (docs/services/mounts.md). The same rule as for Agility XP ({@link Ride}): the
 * first rider of a boat, of a saddled or harnessed mount, or of a pig or strider with its stick. Never a minecart.
 */
public final class Mounts {

    private Mounts() {}

    /** The boat or mount {@code player} steers, or null: on foot, a passenger, or a mount they cannot steer. */
    public static @Nullable Entity vehicleOf(Player player) {
        Entity vehicle = player.getVehicle();
        return vehicle != null && Ride.of(player, vehicle) != null ? vehicle : null;
    }

    /** The mount {@code player} steers right now; empty on foot, as a passenger, in a boat or when dead. */
    public static Optional<LivingEntity> steeredBy(Player player) {
        Entity vehicle = player.getVehicle();
        if (player.isDead() || !(vehicle instanceof LivingEntity mount)) {
            return Optional.empty();
        }
        Ride ride = Ride.of(player, vehicle);
        return ride != null && ride.mode() == MovementMode.MOUNT ? Optional.of(mount) : Optional.empty();
    }
}
