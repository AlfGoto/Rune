package com.alfgoto.rune.gameplay.agility;

import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

/** The boat or mount a player steers (docs/services/steering.md): the same rule as for the XP ({@link Ride}). */
public final class SteeredVehicle {

    private SteeredVehicle() {}

    /**
     * The boat or mount {@code player} steers, or null: on foot, a passenger, a minecart, or a mount they cannot steer
     * (no saddle, llama, no stick for a pig or a strider).
     */
    public static @Nullable Entity of(Player player) {
        Entity vehicle = player.getVehicle();
        return vehicle != null && Ride.of(player, vehicle) != null ? vehicle : null;
    }
}
