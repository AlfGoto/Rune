package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.weapons.Burning;
import com.alfgoto.rune.gameplay.weapons.ShotWeapon;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.entity.ZombieMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Firework rockets shot by a Rune crossbow (docs/jobs/combat-archery/crossbow-fireworks.md). */
class CrossbowFireworkTest {

    /** The vanilla damage of one rocket hit, after stars and distance. */
    private static final double VANILLA = 9;

    private ServerMock server;
    private RunePlugin plugin;
    private ItemRegistry items;
    private ToolLoadout loadout;
    private ActiveEffects effects;
    private Burning burning;
    private PlayerMock player;
    private final List<JobActionEvent> kills = new ArrayList<>();

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        // MockBukkit SKIPS a test on what it lacks: the player joins before the plugin loads (no getVirtualHost for
        // the pack join listener), in a world that has populators (Custom ores).
        server.addWorld(new WorldMock() {
            private final List<BlockPopulator> populators = new ArrayList<>();

            @Override
            public List<BlockPopulator> getPopulators() {
                return populators;
            }
        });
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        items = plugin.context().get(ItemRegistry.class);
        loadout = plugin.context().get(ToolLoadout.class);
        effects = plugin.context().get(ActiveEffects.class);
        burning = plugin.context().get(Burning.class);
        server.getPluginManager().registerEvents(new Recorder(), MockBukkit.createMockPlugin());
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private final class Recorder implements Listener {
        @EventHandler
        public void onAction(JobActionEvent event) {
            if (event.mob() != null) {
                kills.add(event);
            }
        }
    }

    /** Puts the weapon {@code id} in the hand, with each of {@code runes} at Rank 1. */
    private ItemStack hold(String id, String... runes) {
        ItemStack stack = items.create(items.get(id), 1);
        for (String rune : runes) {
            assertEquals(
                    ToolLoadout.Result.INSTALLED,
                    loadout.install(stack, plugin.context().get(RuneRegistry.class).get(rune), 1),
                    rune);
        }
        player.getInventory().setItemInMainHand(stack);
        effects.refresh(player);
        return stack;
    }

    private void holdStick() {
        player.getInventory().setItemInMainHand(new ItemStack(Material.STICK));
        effects.refresh(player);
    }

    private Firework rocket() {
        Firework rocket = player.getWorld().spawn(player.getLocation(), Firework.class);
        rocket.setShooter(player);
        return rocket;
    }

    /** A rocket leaving the crossbow in the main hand. */
    private Firework shoot() {
        Firework rocket = rocket();
        server.getPluginManager()
                .callEvent(new EntityShootBowEvent(
                        player,
                        player.getInventory().getItemInMainHand(),
                        null,
                        rocket,
                        EquipmentSlot.HAND,
                        1f,
                        false));
        return rocket;
    }

    /** The explosion of {@code rocket} reaching {@code victim}, as the server fires it; returns the damage. */
    private double explode(Firework rocket, Entity victim) {
        DamageSource source = DamageSource.builder(DamageType.FIREWORKS)
                .withCausingEntity(player)
                .withDirectEntity(rocket)
                .build();
        var event = new EntityDamageByEntityEvent(rocket, victim, DamageCause.ENTITY_EXPLOSION, source, VANILLA);
        server.getPluginManager().callEvent(event);
        return event.getDamage();
    }

    /**
     * MockBukkit has no last damage and no damage from a source without an entity: this mob takes the fire and the
     * wounds like the server does (a damage event), and remembers what dealt them.
     */
    private final class Target extends ZombieMock {
        private final List<DamageType> taken = new ArrayList<>();
        private double lastDamage;

        private Target() {
            super(CrossbowFireworkTest.this.server, UUID.randomUUID());
        }

        @Override
        public void damage(double amount, DamageSource source) {
            taken.add(source.getDamageType());
        }

        @Override
        public double getLastDamage() {
            return lastDamage;
        }

        @Override
        public void setLastDamage(double damage) {
            lastDamage = damage;
        }
    }

    private Target zombie() {
        Target zombie = new Target();
        zombie.setLocation(player.getLocation());
        server.registerEntity(zombie);
        return zombie;
    }

    private void die(Zombie zombie, Firework rocket) {
        DamageSource source = DamageSource.builder(DamageType.FIREWORKS)
                .withCausingEntity(player)
                .withDirectEntity(rocket)
                .build();
        zombie.setLastDamageCause(
                new EntityDamageByEntityEvent(rocket, zombie, DamageCause.ENTITY_EXPLOSION, source, VANILLA));
        zombie.setKiller(player);
        server.getPluginManager().callEvent(new EntityDeathEvent(zombie, source, new ArrayList<>()));
    }

    @Test
    void anIronCrossbowRocketHitsLikeVanilla() {
        hold("iron_crossbow");
        assertEquals(VANILLA, explode(shoot(), zombie()), 1e-9);
    }

    @Test
    void theRocketScalesWithTheRarityAndTheDamageRune() {
        hold("siege_crossbow"); // 12 damage
        assertEquals(VANILLA * 1.2, explode(shoot(), zombie()), 1e-9);
        hold("iron_crossbow", "damage"); // 10 x 1.2
        assertEquals(VANILLA * 1.2, explode(shoot(), zombie()), 1e-9);
        hold("siege_crossbow", "damage"); // 12 x 1.2
        assertEquals(VANILLA * 1.44, explode(shoot(), zombie()), 1e-9);
    }

    @Test
    void swappingWhileTheRocketFliesChangesNothing() {
        ItemStack crossbow = hold("siege_crossbow", "damage");
        Firework rocket = shoot();
        holdStick();
        assertEquals(VANILLA * 1.44, explode(rocket, zombie()), 1e-9);
        assertEquals(crossbow, plugin.context().get(ShotWeapon.class).weaponOf(rocket).orElseThrow());
    }

    @Test
    void yourOwnBlastStaysVanilla() {
        hold("siege_crossbow", "damage");
        assertEquals(VANILLA, explode(shoot(), player), 1e-9);
    }

    @Test
    void everyMobOfTheExplosionBurnsAndWithers() {
        hold("siege_crossbow", "wither", "fire_aspect");
        Firework rocket = shoot();
        holdStick();
        List<Target> mobs = List.of(zombie(), zombie());
        for (Target mob : mobs) {
            explode(rocket, mob);
            assertTrue(burning.isBurning(mob));
        }
        server.getScheduler().performTicks(20);
        for (Target mob : mobs) {
            assertTrue(mob.taken.contains(DamageType.ON_FIRE), "fire");
            assertTrue(mob.taken.contains(DamageType.MAGIC), "wither");
        }
    }

    @Test
    void aRocketKillGivesArcheryXpForTheCrossbowAfterASwap() {
        ItemStack crossbow = hold("iron_crossbow");
        Firework rocket = shoot();
        hold("test_sword");
        die(zombie(), rocket);
        assertEquals(1, kills.size());
        assertEquals("archery", kills.getFirst().job().id());
        assertEquals(crossbow, kills.getFirst().tool());
        assertTrue(kills.getFirst().xp() > 0);
    }

    @Test
    void aVanillaCrossbowChangesNothing() {
        player.getInventory().setItemInMainHand(new ItemStack(Material.CROSSBOW));
        effects.refresh(player);
        assertUntouched(shoot());
    }

    @Test
    void aGlidingOrPlacedRocketChangesNothing() {
        // No shot event, even with a Rune crossbow full of Runes in the hand.
        hold("siege_crossbow", "wither", "fire_aspect");
        assertUntouched(rocket());
    }

    private void assertUntouched(Firework rocket) {
        Zombie zombie = zombie();
        assertEquals(VANILLA, explode(rocket, zombie), 1e-9);
        assertFalse(burning.isBurning(zombie));
        die(zombie, rocket);
        assertTrue(kills.isEmpty());
    }
}
