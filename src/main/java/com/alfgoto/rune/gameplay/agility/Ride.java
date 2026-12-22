package com.alfgoto.rune.gameplay.agility;

import com.alfgoto.rune.gameplay.jobs.MovementMode;
import java.util.List;
import java.util.UUID;
import org.bukkit.entity.Boat;
import org.bukkit.entity.Entity;
import org.bukkit.entity.HappyGhast;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Steerable;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.PlayerInventory;
import org.jspecify.annotations.Nullable;

/**
 * How a player travels when not on foot (docs/jobs/agility.md, "XP").
 *
 * @param steering what makes the movement the player's own
 * @param vehicle the boat or mount, null while gliding
 */
record Ride(MovementMode mode, Steering steering, @Nullable UUID vehicle) {

    enum Steering {
        /** Moving counts only the way the movement keys push. */
        KEYS,
        /** Pigs and striders: they go where the rider looks, with no key held. */
        LOOK,
        /** Gliding: no key is needed, every direction counts. */
        FREE
    }

    static final Ride GLIDE = new Ride(MovementMode.GLIDE, Steering.FREE, null);

    /**
     * The ride of {@code player} on {@code vehicle}, or null when they earn nothing there: a passenger, a minecart, or a
     * mount they cannot steer (no saddle, llama, no stick for a pig or a strider).
     */
    static @Nullable Ride of(Player player, Entity vehicle) {
        List<Entity> passengers = vehicle.getPassengers();
        if (vehicle.isInsideVehicle()
                || passengers.isEmpty()
                || !passengers.getFirst().getUniqueId().equals(player.getUniqueId())) {
            return null; // Only the first rider steers.
        }
        UUID id = vehicle.getUniqueId();
        if (vehicle instanceof Boat) {
            return new Ride(MovementMode.BOAT, Steering.KEYS, id);
        }
        if (vehicle instanceof Steerable steerable) {
            return steerable.hasSaddle() && holds(player, steerable)
                    ? new Ride(MovementMode.MOUNT, Steering.LOOK, id)
                    : null;
        }
        if (vehicle instanceof LivingEntity mount && harnessed(mount)) {
            return new Ride(MovementMode.MOUNT, Steering.KEYS, id);
        }
        return null;
    }

    private static boolean holds(Player player, Steerable mount) {
        PlayerInventory inventory = player.getInventory();
        return inventory.getItemInMainHand().getType() == mount.getSteerMaterial()
                || inventory.getItemInOffHand().getType() == mount.getSteerMaterial();
    }

    /** A saddle (horses, camels, nautiluses...; a llama cannot wear one) or the harness of a Happy Ghast. */
    private static boolean harnessed(LivingEntity mount) {
        EntityEquipment equipment = mount.getEquipment();
        if (equipment == null) {
            return false;
        }
        EquipmentSlot slot = mount instanceof HappyGhast ? EquipmentSlot.BODY : EquipmentSlot.SADDLE;
        return !equipment.getItem(slot).isEmpty();
    }
}
