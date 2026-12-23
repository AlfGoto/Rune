package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import io.papermc.paper.event.entity.EntityLoadCrossbowEvent;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Firework;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.CrossbowMeta;
import org.bukkit.inventory.meta.FireworkMeta;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** The Repeater's reload with bolts and rockets (docs/jobs/combat-archery/repeater-fireworks.md). */
class RepeaterListenerTest {

    private ServerMock server;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        // MockBukkit SKIPS a test on what it lacks: the player joins before the plugin loads (no getVirtualHost for
        // the pack join listener), in a world that has populators (Custom ores).
        WorldMock world = new WorldMock() {
            private final List<BlockPopulator> populators = new ArrayList<>();

            @Override
            public List<BlockPopulator> getPopulators() {
                return populators;
            }
        };
        server.addWorld(world);
        player = server.addPlayer();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        player.teleport(new Location(world, 0, 64, 0));
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        player.getInventory().setItemInMainHand(items.create(items.get("repeater"), 1));
        plugin.context().get(ActiveEffects.class).refresh(player);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private static ItemStack rocket() {
        ItemStack rocket = new ItemStack(Material.FIREWORK_ROCKET);
        FireworkMeta meta = (FireworkMeta) rocket.getItemMeta();
        meta.addEffect(FireworkEffect.builder().withColor(Color.RED).with(FireworkEffect.Type.STAR).build());
        meta.setPower(2);
        rocket.setItemMeta(meta);
        return rocket;
    }

    private List<ItemStack> loaded() {
        return ((CrossbowMeta) player.getInventory().getItemInMainHand().getItemMeta()).getChargedProjectiles();
    }

    private void charge(List<ItemStack> projectiles) {
        ItemStack crossbow = player.getInventory().getItemInMainHand();
        CrossbowMeta meta = (CrossbowMeta) crossbow.getItemMeta();
        meta.setChargedProjectiles(projectiles);
        crossbow.setItemMeta(meta);
        player.getInventory().setItemInMainHand(crossbow);
    }

    /** A reload like the server's: the load event, then the item goes in the crossbow. */
    private void load(ItemStack ammo) {
        ItemStack crossbow = player.getInventory().getItemInMainHand();
        server.getPluginManager().callEvent(new EntityLoadCrossbowEvent(player, crossbow, EquipmentSlot.HAND));
        player.getInventory().setItemInMainHand(crossbow);
        charge(List.of(ammo.asOne()));
    }

    /** A click like the server's: the crossbow is emptied, then the shot event, then one tick. */
    private Entity shoot(boolean giveConsumable) {
        ItemStack ammo = loaded().getFirst();
        charge(List.of());
        Entity projectile;
        if (ammo.getType() == Material.FIREWORK_ROCKET) {
            Firework firework = player.getWorld().spawn(player.getLocation(), Firework.class);
            firework.setFireworkMeta((FireworkMeta) ammo.getItemMeta());
            projectile = firework;
        } else {
            Arrow arrow = player.getWorld().spawn(player.getLocation(), Arrow.class);
            // A player's shot can be picked up (the mock's default cannot).
            arrow.setPickupStatus(AbstractArrow.PickupStatus.ALLOWED);
            projectile = arrow;
        }
        server.getPluginManager().callEvent(new EntityShootBowEvent(
                player, player.getInventory().getItemInMainHand(), giveConsumable ? ammo : null, projectile,
                EquipmentSlot.HAND, 1.0f, false));
        server.getScheduler().performOneTick();
        return projectile;
    }

    /** Shoots until the crossbow is empty and gives what was in it before each click. */
    private List<ItemStack> empty(boolean giveConsumable) {
        List<ItemStack> shots = new ArrayList<>();
        while (!loaded().isEmpty() && shots.size() < 10) {
            shots.add(loaded().getFirst());
            shoot(giveConsumable);
        }
        return shots;
    }

    @Test
    void oneRocketGivesThreeIdenticalShots() {
        player.getInventory().setItemInOffHand(rocket().asQuantity(4));
        load(rocket());

        assertEquals(List.of(rocket(), rocket(), rocket()), empty(true));
        // The listener never takes a rocket: only the server's reload does.
        assertEquals(4, player.getInventory().getItemInOffHand().getAmount());
    }

    @Test
    void rocketIsRebuiltWhenTheEventGivesNoItem() {
        load(rocket());

        assertEquals(List.of(rocket(), rocket(), rocket()), empty(false));
    }

    @Test
    void boltsAndRocketsNeverMix() {
        ItemStack bolt = new ItemStack(Material.ARROW);
        for (ItemStack ammo : List.of(rocket(), bolt, rocket())) {
            load(ammo);
            assertEquals(List.of(ammo, ammo, ammo), empty(true));
        }
    }

    @Test
    void onlyTheFirstBoltCanBePickedUp() {
        load(new ItemStack(Material.ARROW));

        assertEquals(AbstractArrow.PickupStatus.ALLOWED, pickup(shoot(true)));
        assertEquals(AbstractArrow.PickupStatus.DISALLOWED, pickup(shoot(true)));
        assertEquals(AbstractArrow.PickupStatus.DISALLOWED, pickup(shoot(true)));
        assertTrue(loaded().isEmpty());
    }

    private static AbstractArrow.PickupStatus pickup(Entity arrow) {
        return ((AbstractArrow) arrow).getPickupStatus();
    }
}
