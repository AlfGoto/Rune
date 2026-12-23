package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.gameplay.items.ArmorKind;
import com.alfgoto.rune.gameplay.items.ArmorSpec;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.jobs.LevelCurve;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.PlayerLoadout;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.storage.PlayerStorage;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.attribute.AttributeInstanceMock;
import org.mockbukkit.mockbukkit.entity.HorseMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** "On a mount, the player's Runes take effect on the mount" (docs/jobs/agility.md). */
class MountRunesTest {

    private static final double SPEED = 0.2;
    private static final double GRAVITY = 0.08;
    private static final double STEP = 1;

    private ServerMock server;
    private RunePlugin plugin;
    private WorldMock world;
    private PlayerMock player;
    private TestHorse horse;
    private int pieces;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        // MockBukkit reports what it lacks by SKIPPING the test: the world needs populators (Custom ores).
        world = new WorldMock() {
            private final List<BlockPopulator> populators = new ArrayList<>();

            @Override
            public List<BlockPopulator> getPopulators() {
                return populators;
            }
        };
        server.addWorld(world);
        plugin = MockBukkit.load(RunePlugin.class);
        PlayerJoinEvent.getHandlerList().unregister(plugin);
        player = server.addPlayer();
        player.teleport(new Location(world, 0.5, 64, 0.5));
        plugin.context()
                .get(PlayerStorage.class)
                .set(player.getUniqueId(), "account/xp", Double.toString(new LevelCurve(200, 1.3).totalXpForLevel(100)));
        horse = horse();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    /** A mock horse has no movement attributes and is never on the ground: give it both. */
    private static final class TestHorse extends HorseMock {

        private final Map<Attribute, AttributeInstanceMock> attributes = new HashMap<>();
        private boolean onGround = true;

        TestHorse(ServerMock server) {
            super(server, UUID.randomUUID());
            add(Attribute.MOVEMENT_SPEED, SPEED);
            add(Attribute.FLYING_SPEED, 0.4);
            add(Attribute.GRAVITY, GRAVITY);
            add(Attribute.STEP_HEIGHT, STEP);
            add(Attribute.MOVEMENT_EFFICIENCY, 0);
        }

        private void add(Attribute attribute, double base) {
            attributes.put(attribute, new AttributeInstanceMock(attribute, base));
        }

        @Override
        public AttributeInstance getAttribute(Attribute attribute) {
            // Null while the parent constructor runs.
            return attributes != null && attributes.containsKey(attribute)
                    ? attributes.get(attribute)
                    : super.getAttribute(attribute);
        }

        @Override
        public boolean isOnGround() {
            return onGround;
        }
    }

    private TestHorse horse() {
        TestHorse mount = new TestHorse(server);
        mount.setLocation(player.getLocation());
        server.registerEntity(mount);
        mount.getEquipment().setItem(EquipmentSlot.SADDLE, ItemStack.of(Material.SADDLE));
        return mount;
    }

    private void wear(ArmorKind kind, String rune, int rank) {
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        ItemStack piece = items.create(
                items.register(RuneItem.armor(
                        "mount_test_" + pieces++, Rarity.LEGENDARY, "test_rune", ArmorSpec.of(kind))),
                1);
        assertEquals(
                ToolLoadout.Result.INSTALLED,
                plugin.context()
                        .get(ToolLoadout.class)
                        .install(piece, plugin.context().get(RuneRegistry.class).get(rune), rank));
        switch (kind) {
            case LEGGINGS -> player.getInventory().setLeggings(piece);
            default -> player.getInventory().setBoots(piece);
        }
    }

    private void swiftness(int rank) {
        plugin.context()
                .get(PlayerLoadout.class)
                .install(player.getUniqueId(), plugin.context().get(RuneRegistry.class).get("swiftness"), rank);
    }

    private void beat() {
        server.getScheduler().performTicks(4);
    }

    private static double value(LivingEntity entity, Attribute attribute) {
        return entity.getAttribute(attribute).getValue();
    }

    /** Swiftness 4 (+20%), Moon Jump 5 (-50% gravity) and Auto-step 3 (2 blocks), then on the horse. */
    private void rideWithRunes() {
        swiftness(4);
        wear(ArmorKind.BOOTS, "moon_jump", 5);
        wear(ArmorKind.LEGGINGS, "auto_step", 3);
        horse.addPassenger(player);
        beat();
    }

    private void assertChanged(LivingEntity mount) {
        assertEquals(SPEED * 1.2, value(mount, Attribute.MOVEMENT_SPEED), 1e-9);
        assertEquals(GRAVITY * 0.5, value(mount, Attribute.GRAVITY), 1e-9);
        assertEquals(2, value(mount, Attribute.STEP_HEIGHT), 1e-9);
    }

    private void assertNormal(LivingEntity mount) {
        assertEquals(SPEED, value(mount, Attribute.MOVEMENT_SPEED), 1e-9);
        assertEquals(0.4, value(mount, Attribute.FLYING_SPEED), 1e-9);
        assertEquals(GRAVITY, value(mount, Attribute.GRAVITY), 1e-9);
        assertEquals(STEP, value(mount, Attribute.STEP_HEIGHT), 1e-9);
        assertEquals(0, value(mount, Attribute.MOVEMENT_EFFICIENCY), 1e-9);
    }

    @Test
    void swiftnessMoonJumpAndAutoStepChangeTheMount() {
        rideWithRunes();
        assertChanged(horse);
        // A Happy Ghast flies with this one.
        assertEquals(0.4 * 1.2, value(horse, Attribute.FLYING_SPEED), 1e-9);
    }

    @Test
    void theRidersOwnAutoStepIsOff() {
        // Asked straight: a mock player has no step height to read.
        wear(ArmorKind.LEGGINGS, "auto_step", 3);
        AutoStep step = new AutoStep(plugin.context().get(ActiveEffects.class), new AttributeLayers(plugin));
        assertEquals(2, step.apply(player, false), 1e-9, "on foot");
        horse.addPassenger(player);
        assertEquals(0, step.apply(player, false), 1e-9, "riding");
    }

    @Test
    void soulSpeedChangesTheMountOnSoulSandOnly() {
        wear(ArmorKind.BOOTS, "soul_speed", 2);
        horse.addPassenger(player);
        beat();
        assertEquals(0, value(horse, Attribute.MOVEMENT_EFFICIENCY), 1e-9);
        world.getBlockAt(0, 63, 0).setType(Material.SOUL_SAND);
        beat();
        assertEquals(0.6, value(horse, Attribute.MOVEMENT_EFFICIENCY), 1e-9);
        world.getBlockAt(0, 63, 0).setType(Material.STONE);
        beat();
        assertEquals(0, value(horse, Attribute.MOVEMENT_EFFICIENCY), 1e-9);
    }

    @Test
    void frostWalkerFreezesTheWaterAroundTheMount() {
        world.getBlockAt(2, 63, 0).setType(Material.WATER);
        wear(ArmorKind.BOOTS, "frost_walker", 1);
        horse.onGround = false;
        horse.addPassenger(player);
        beat();
        assertEquals(Material.WATER, world.getBlockAt(2, 63, 0).getType(), "in the air");
        horse.onGround = true;
        beat();
        assertEquals(Material.FROSTED_ICE, world.getBlockAt(2, 63, 0).getType());
    }

    @Test
    void featherFallingProtectsTheMountAndNotTheRiderWhoSteers() {
        wear(ArmorKind.BOOTS, "feather_falling", 5); // 40%
        assertEquals(6, fallDamage(player), 1e-9, "on foot");
        horse.addPassenger(player);
        assertEquals(6, fallDamage(horse), 1e-9, "the mount");
        assertEquals(10, fallDamage(player), 1e-9, "the rider");
        horse.removePassenger(player);
        assertEquals(10, fallDamage(horse), 1e-9, "nobody rides");
    }

    private double fallDamage(LivingEntity entity) {
        EntityDamageEvent event = new EntityDamageEvent(entity, DamageCause.FALL, 10.0);
        server.getPluginManager().callEvent(event);
        return event.getDamage();
    }

    @Test
    void aPassengerChangesNothingAndKeepsTheirOwnRune() {
        PlayerMock driver = server.addPlayer();
        driver.teleport(player.getLocation());
        horse.addPassenger(driver);
        wear(ArmorKind.BOOTS, "feather_falling", 5);
        rideWithRunes();
        assertNormal(horse);
        wear(ArmorKind.BOOTS, "feather_falling", 5);
        assertEquals(6, fallDamage(player), 1e-9);
        assertEquals(10, fallDamage(horse), 1e-9);
    }

    @Test
    void anUnsaddledHorseIsNotSteered() {
        horse.getEquipment().setItem(EquipmentSlot.SADDLE, null);
        rideWithRunes();
        assertNormal(horse);
    }

    @Test
    void theDismountClearsTheMountAtOnce() {
        rideWithRunes();
        server.getPluginManager().callEvent(new EntityDismountEvent(player, horse));
        assertNormal(horse);
    }

    @Test
    void leavingWithNoEventIsSeenOnTheNextBeat() {
        rideWithRunes();
        TestHorse other = horse();
        horse.removePassenger(player);
        other.addPassenger(player);
        beat();
        assertNormal(horse);
        assertChanged(other);
    }

    @Test
    void takingTheRuneOffClearsTheMount() {
        rideWithRunes();
        player.getInventory().setBoots(null);
        player.getInventory().setLeggings(null);
        beat();
        assertEquals(GRAVITY, value(horse, Attribute.GRAVITY), 1e-9);
        assertEquals(STEP, value(horse, Attribute.STEP_HEIGHT), 1e-9);
    }

    @Test
    void deathClearsTheMount() {
        rideWithRunes();
        player.setHealth(0);
        assertNormal(horse);
    }

    @Test
    void quitClearsTheMount() {
        rideWithRunes();
        server.getPluginManager()
                .callEvent(new PlayerQuitEvent(
                        player, net.kyori.adventure.text.Component.empty(), PlayerQuitEvent.QuitReason.DISCONNECTED));
        assertNormal(horse);
    }

    @Test
    void theServerStopClearsTheMount() {
        rideWithRunes();
        server.getPluginManager().disablePlugin(plugin);
        assertNormal(horse);
    }
}
