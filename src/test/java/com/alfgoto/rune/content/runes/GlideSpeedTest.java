package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.input.JumpPressEvent;
import com.alfgoto.rune.gameplay.agility.GlideSpeed;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.jobs.LevelCurve;
import com.alfgoto.rune.gameplay.runes.PlayerLoadout;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout.Result;
import com.alfgoto.rune.storage.PlayerStorage;
import com.destroystokyo.paper.event.player.PlayerElytraBoostEvent;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Firework;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.attribute.AttributeInstanceMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Faster gliding with a speed bonus (docs/jobs/agility.md), with the shipped numbers. */
class GlideSpeedTest {

    private static final double GRAVITY = 0.08;

    /** A normal rocket, blocks per tick (config {@code agility.glide.rocket-speed}). */
    private static final double ROCKET = 1.7;

    /** Counts the velocities sent. MockBukkit has no gravity attribute and no firework boost: given here. */
    private static final class Glider extends PlayerMock {
        private final AttributeInstanceMock gravity = new AttributeInstanceMock(Attribute.GRAVITY, GRAVITY);
        int sent;
        int ticks = 1000;

        Glider(ServerMock server) {
            super(server, "Glider");
        }

        @Override
        public AttributeInstance getAttribute(Attribute attribute) {
            return attribute == Attribute.GRAVITY ? gravity : super.getAttribute(attribute);
        }

        @Override
        public void setVelocity(Vector velocity) {
            sent++;
            super.setVelocity(velocity);
        }

        @Override
        public Firework fireworkBoost(ItemStack firework) {
            return getWorld().spawn(getLocation(), Firework.class);
        }

        @Override
        public int getTicksLived() {
            return ticks;
        }
    }

    private ServerMock server;
    private RunePlugin plugin;
    private Glider player;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        // MockBukkit SKIPS a test on what it lacks: it has no getVirtualHost for the pack join listener.
        PlayerJoinEvent.getHandlerList().unregister(plugin);
        player = new Glider(server);
        server.addPlayer(player);
        plugin.context()
                .get(PlayerStorage.class)
                .set(player.getUniqueId(), "account/xp", Double.toString(new LevelCurve(200, 1.3).totalXpForLevel(100)));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private void install(String rune, int rank) {
        assertEquals(
                Result.INSTALLED,
                plugin.context()
                        .get(PlayerLoadout.class)
                        .install(player.getUniqueId(), plugin.context().get(RuneRegistry.class).get(rune), rank));
        beat();
    }

    private void wearLeggings(String id) {
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        player.getInventory().setLeggings(items.create(items.get(id), 1));
        beat();
    }

    private void modifier(NamespacedKey key, double amount) {
        player.getAttribute(Attribute.MOVEMENT_SPEED)
                .addTransientModifier(
                        new AttributeModifier(key, amount, AttributeModifier.Operation.MULTIPLY_SCALAR_1));
    }

    /** Long enough for every attribute Heartbeat (Swiftness, Gale). */
    private void beat() {
        server.getScheduler().performTicks(20);
    }

    private void tick() {
        server.getScheduler().performTicks(1);
    }

    private void glide() {
        player.setGliding(true);
        tick();
    }

    private double gravity() {
        return player.getAttribute(Attribute.GRAVITY).getValue();
    }

    private Firework useRocket() {
        Firework rocket = player.getWorld().spawn(player.getLocation(), Firework.class);
        server.getPluginManager()
                .callEvent(new PlayerElytraBoostEvent(
                        player, ItemStack.of(Material.FIREWORK_ROCKET), rocket, EquipmentSlot.HAND));
        return rocket;
    }

    @Test
    void swiftnessAndGaleCountTogether() {
        install("swiftness", 5); // +25%
        wearLeggings("gale_legendary_leggings"); // +20%
        glide();
        assertEquals(1.25 * 1.2 - 1, GlideSpeed.bonus(player), 1e-6);
        assertEquals(GRAVITY * 1.25 * 1.2, gravity(), 1e-6);
    }

    @Test
    void anySourceCountsButSprintingAndSlowdownsDoNot() {
        modifier(NamespacedKey.minecraft("sprinting"), 0.3);
        modifier(NamespacedKey.minecraft("effect.slowness"), -0.45);
        glide();
        assertEquals(0, GlideSpeed.bonus(player), 1e-9);
        assertEquals(GRAVITY, gravity(), 1e-9);
        // A vanilla Speed II potion, still slowed and sprinting.
        modifier(NamespacedKey.minecraft("effect.speed"), 0.4);
        tick();
        assertEquals(0.4, GlideSpeed.bonus(player), 1e-6);
        assertEquals(GRAVITY * 1.4, gravity(), 1e-6);
    }

    @Test
    void theBonusLeavesWithTheWings() {
        install("swiftness", 5);
        assertEquals(GRAVITY, gravity(), 1e-9);
        glide();
        assertEquals(GRAVITY * 1.25, gravity(), 1e-6);
        player.setGliding(false);
        tick();
        assertEquals(GRAVITY, gravity(), 1e-9);
    }

    @Test
    void aLongGlideSettlesAtTheSameFlightTimesTheBonus() {
        glide();
        double vanillaGravity = gravity();
        install("swiftness", 5);
        double fasterGravity = gravity();
        // Level flight, a dive, a climb.
        for (double pitch : new double[] {0, 30, -20}) {
            // Long enough for the elytra's slow up-and-down swing to die out.
            Vector vanilla = fly(vanillaGravity, pitch, 3000);
            Vector faster = fly(fasterGravity, pitch, 3000);
            assertEquals(vanilla.getY() * 1.25, faster.getY(), 1e-6);
            assertEquals(vanilla.getZ() * 1.25, faster.getZ(), 1e-6);
            // Stable: more time changes nothing.
            assertEquals(0, faster.distance(fly(fasterGravity, pitch, 6000)), 1e-6);
        }
        // Gliding itself sends no velocity.
        server.getScheduler().performTicks(100);
        assertEquals(0, player.sent);
    }

    @Test
    void aRocketGetsTheSamePercent() {
        install("swiftness", 5);
        glide();
        Firework rocket = useRocket();
        tick();
        assertEquals(1.25 * ROCKET, player.getVelocity().getZ(), 1e-6);
        rocket.remove();
        player.sent = 0;
        server.getScheduler().performTicks(5);
        assertEquals(0, player.sent);
    }

    @Test
    void theGlidingDashGetsTheSamePercent() {
        install("swiftness", 5);
        install("dash", 5); // 180% of a rocket
        glide();
        player.ticks += 40;
        server.getPluginManager().callEvent(new JumpPressEvent(player, JumpPressEvent.Where.GLIDING, 0));
        tick();
        assertEquals(1.8 * 1.25 * ROCKET, player.getVelocity().getZ(), 1e-6);
        // A plain rocket on top never slows the Dash down.
        useRocket();
        tick();
        assertEquals(1.8 * 1.25 * ROCKET, player.getVelocity().getZ(), 1e-6);
    }

    @Test
    void withNoBonusTheVelocityIsNeverTouched() {
        glide();
        useRocket();
        server.getScheduler().performTicks(100);
        assertEquals(0, player.sent);
        assertTrue(player.getAttribute(Attribute.GRAVITY).getModifiers().isEmpty());
    }

    /**
     * The velocity after {@code ticks} of vanilla elytra flight (LivingEntity#updateFallFlyingMovement), looking
     * south at {@code pitch} degrees (positive = down).
     */
    private static Vector fly(double gravity, double pitch, int ticks) {
        double radians = Math.toRadians(pitch);
        double lookY = -Math.sin(radians);
        double lookZ = Math.cos(radians);
        double lift = lookZ * lookZ;
        double y = 0;
        double z = 0.5;
        for (int tick = 0; tick < ticks; tick++) {
            double speed = Math.abs(z);
            y += gravity * (-1 + lift * 0.75);
            if (y < 0) {
                double convert = y * -0.1 * lift;
                y += convert;
                z += convert;
            }
            if (radians < 0) {
                double convert = speed * lookY * 0.04;
                y += convert * 3.2;
                z -= convert;
            }
            z += (speed - z) * 0.1;
            y *= 0.98;
            z *= 0.99;
        }
        return new Vector(0, y, z);
    }
}
