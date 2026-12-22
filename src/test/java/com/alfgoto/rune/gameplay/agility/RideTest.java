package com.alfgoto.rune.gameplay.agility;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.alfgoto.rune.gameplay.jobs.MovementMode;
import org.bukkit.Material;
import org.bukkit.entity.Camel;
import org.bukkit.entity.Entity;
import org.bukkit.entity.HappyGhast;
import org.bukkit.entity.Horse;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Llama;
import org.bukkit.entity.Minecart;
import org.bukkit.entity.Nautilus;
import org.bukkit.entity.Pig;
import org.bukkit.entity.boat.OakBoat;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Who steers what ({@link Ride}). */
class RideTest {

    private ServerMock server;
    private WorldMock world;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
        player = server.addPlayer();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private <T extends Entity> T spawn(Class<T> type) {
        return world.spawn(player.getLocation(), type);
    }

    private Ride ride(Entity vehicle) {
        vehicle.addPassenger(player);
        return Ride.of(player, vehicle);
    }

    @Test
    void theFirstInABoatSteersIt() {
        assertEquals(MovementMode.BOAT, ride(spawn(OakBoat.class)).mode());
    }

    @Test
    void aPassengerEarnsNothing() {
        OakBoat boat = spawn(OakBoat.class);
        boat.addPassenger(server.addPlayer());
        assertNull(ride(boat));
    }

    @Test
    void minecartsGiveNothing() {
        assertNull(ride(spawn(Minecart.class)));
    }

    @Test
    void aHorseNeedsASaddle() {
        Horse horse = spawn(Horse.class);
        assertNull(ride(horse));
        horse.getEquipment().setItem(EquipmentSlot.SADDLE, ItemStack.of(Material.SADDLE));
        assertEquals(Ride.Steering.KEYS, Ride.of(player, horse).steering());
    }

    @Test
    void aCamelIsSteeredWithTheKeys() {
        assertSaddledIsSteeredWithTheKeys(spawn(Camel.class));
    }

    @Test
    void aNautilusIsSteeredWithTheKeys() {
        assertSaddledIsSteeredWithTheKeys(spawn(Nautilus.class));
    }

    private void assertSaddledIsSteeredWithTheKeys(LivingEntity mount) {
        mount.getEquipment().setItem(EquipmentSlot.SADDLE, ItemStack.of(Material.SADDLE));
        Ride ride = ride(mount);
        assertEquals(MovementMode.MOUNT, ride.mode());
        assertEquals(Ride.Steering.KEYS, ride.steering());
    }

    @Test
    void aHappyGhastNeedsAHarness() {
        HappyGhast ghast = spawn(HappyGhast.class);
        assertNull(ride(ghast));
        ghast.getEquipment().setItem(EquipmentSlot.BODY, ItemStack.of(Material.BLUE_HARNESS));
        Ride ride = Ride.of(player, ghast);
        assertEquals(MovementMode.MOUNT, ride.mode());
        assertEquals(Ride.Steering.KEYS, ride.steering());
    }

    @Test
    void aLlamaCannotBeSteered() {
        assertNull(ride(spawn(Llama.class)));
    }

    @Test
    void aPigNeedsASaddleAndTheStick() {
        Pig pig = spawn(Pig.class);
        pig.setSaddle(true);
        assertNull(ride(pig));
        player.getInventory().setItemInOffHand(ItemStack.of(Material.CARROT_ON_A_STICK));
        assertEquals(Ride.Steering.LOOK, Ride.of(player, pig).steering());
    }
}
