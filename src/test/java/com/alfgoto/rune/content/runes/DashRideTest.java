package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.input.Direction;
import com.alfgoto.rune.foundations.input.DoubleTapEvent;
import com.alfgoto.rune.foundations.input.JumpPressEvent;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.jobs.LevelCurve;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import com.alfgoto.rune.gameplay.runes.PlayerLoadout;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout.Result;
import com.alfgoto.rune.storage.PlayerStorage;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Camel;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Horse;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Strider;
import org.bukkit.entity.boat.OakBoat;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.EntityMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** The Dash Rune in a boat and on a mount (docs/jobs/agility/dash-vehicles.md), with the shipped numbers. */
class DashRideTest {

    private static final double BOAT_PUSH = 0.8;
    private static final double MOUNT_PUSH = 1.2;
    private static final double LIFT = 0.25;

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private final List<EffectUsedEvent> used = new ArrayList<>();

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        // MockBukkit SKIPS a test on what it lacks: it has no getVirtualHost for the pack join listener.
        PlayerJoinEvent.getHandlerList().unregister(plugin);
        player = server.addPlayer();
        // A high Account Level so Capacity does not get in the way.
        plugin.context()
                .get(PlayerStorage.class)
                .set(player.getUniqueId(), "account/xp", Double.toString(new LevelCurve(200, 1.3).totalXpForLevel(100)));
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void onUsed(EffectUsedEvent event) {
                used.add(event);
            }
        }, plugin);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private void install(int rank) {
        assertEquals(
                Result.INSTALLED,
                plugin.context()
                        .get(PlayerLoadout.class)
                        .install(player.getUniqueId(), plugin.context().get(RuneRegistry.class).get("dash"), rank));
    }

    private <T extends Entity> T spawn(Class<T> type) {
        return player.getWorld().spawn(player.getLocation(), type);
    }

    private <T extends LivingEntity> T saddled(Class<T> type) {
        T mount = spawn(type);
        mount.getEquipment().setItem(EquipmentSlot.SADDLE, ItemStack.of(Material.SADDLE));
        return mount;
    }

    private <T extends Entity> T ride(T vehicle) {
        vehicle.addPassenger(player);
        return vehicle;
    }

    private void space(JumpPressEvent.Where where) {
        server.getPluginManager().callEvent(new JumpPressEvent(player, where, 0));
    }

    private void tap(Direction direction) {
        server.getPluginManager().callEvent(new DoubleTapEvent(player, direction, false));
    }

    private void ticks(int ticks) {
        server.getScheduler().performTicks(ticks);
    }

    private double remaining() {
        return plugin.context().get(CooldownService.class).remaining(player.getUniqueId(), "dash");
    }

    /** Yaw 0: forward is +Z. */
    private static void assertVelocity(Entity entity, double z, double y) {
        Vector velocity = entity.getVelocity();
        assertEquals(0, velocity.getX(), 1e-6);
        assertEquals(y, velocity.getY(), 1e-6);
        assertEquals(z, velocity.getZ(), 1e-6);
    }

    @Test
    void spaceInABoatIsATurboInSmallPushes() {
        install(1);
        OakBoat boat = ride(spawn(OakBoat.class));
        space(JumpPressEvent.Where.BOAT);
        assertEquals("dash_boat", used.get(0).effectId());
        assertEquals(10, remaining(), 0.1);
        ticks(2);
        assertVelocity(boat, BOAT_PUSH / 5, 0);
        ticks(8);
        assertVelocity(boat, BOAT_PUSH, 0);
        boat.setVelocity(new Vector());
        ticks(4);
        assertVelocity(boat, 0, 0);
    }

    @Test
    void aRankFiveTurboIsEightyPercentStronger() {
        install(5);
        OakBoat boat = ride(spawn(OakBoat.class));
        space(JumpPressEvent.Where.BOAT);
        // Before the ticks: the cooldown runs on real time, and a slow CI machine takes more than 0.1 s for them.
        assertEquals(4, remaining(), 0.1);
        ticks(10);
        assertVelocity(boat, 1.8 * BOAT_PUSH, 0);
    }

    @Test
    void theTurboAddsToTheSpeedOfTheBoat() {
        install(1);
        OakBoat boat = ride(spawn(OakBoat.class));
        ticks(1);
        Location next = boat.getLocation().add(0, 0, 0.5);
        ((EntityMock) boat).setLocation(next);
        ticks(1);
        space(JumpPressEvent.Where.BOAT);
        ticks(2);
        assertEquals(0.5 + BOAT_PUSH / 5, boat.getVelocity().getZ(), 1e-6);
    }

    @Test
    void gettingOffEndsTheTurbo() {
        install(1);
        OakBoat boat = ride(spawn(OakBoat.class));
        space(JumpPressEvent.Where.BOAT);
        boat.removePassenger(player);
        ticks(10);
        assertVelocity(boat, 0, 0);
    }

    private void assertMountDashes(LivingEntity mount) {
        install(1);
        ride(mount);
        tap(Direction.FORWARD);
        assertVelocity(mount, MOUNT_PUSH, LIFT);
        assertEquals("dash_mount", used.get(0).effectId());
        assertEquals(10, remaining(), 0.1);
    }

    @Test
    void aDoubleTapPushesAHorse() {
        assertMountDashes(saddled(Horse.class));
    }

    @Test
    void aDoubleTapPushesACamel() {
        assertMountDashes(saddled(Camel.class));
    }

    @Test
    void aDoubleTapPushesAStrider() {
        player.getInventory().setItemInMainHand(ItemStack.of(Material.WARPED_FUNGUS_ON_A_STICK));
        Strider strider = spawn(Strider.class);
        strider.setSaddle(true);
        assertMountDashes(strider);
    }

    @Test
    void thePushGoesTheWayOfTheKeyAndGrowsWithTheRank() {
        install(5);
        Horse horse = ride(saddled(Horse.class));
        tap(Direction.BACK);
        // Rank 5 = 10 blocks: 8 more than Rank 1, at the on foot push per block.
        assertVelocity(horse, -(MOUNT_PUSH + 8 / 4.03), LIFT);
    }

    @Test
    void aPassengerCannotDash() {
        install(1);
        OakBoat boat = spawn(OakBoat.class);
        boat.addPassenger(server.addPlayer());
        ride(boat);
        space(JumpPressEvent.Where.BOAT);
        ticks(10);
        assertVelocity(boat, 0, 0);
        boat.removePassenger(player);

        Camel camel = saddled(Camel.class);
        camel.addPassenger(server.addPlayer());
        ride(camel);
        tap(Direction.FORWARD);
        assertVelocity(camel, 0, 0);
        assertTrue(used.isEmpty());
        assertEquals(0, remaining(), 1e-9);
    }

    @Test
    void noDashOnAMountThatIsNotSteeredOrWhileSneaking() {
        install(1);
        Horse bare = ride(spawn(Horse.class));
        tap(Direction.FORWARD);
        bare.removePassenger(player);

        ride(saddled(Horse.class));
        server.getPluginManager().callEvent(new DoubleTapEvent(player, Direction.FORWARD, true));
        assertTrue(used.isEmpty());
        assertEquals(0, remaining(), 1e-9);
    }

    @Test
    void spaceOnAMountAndADoubleTapInABoatDoNothing() {
        install(1);
        Horse horse = ride(saddled(Horse.class));
        space(JumpPressEvent.Where.MOUNT);
        horse.removePassenger(player);
        OakBoat boat = ride(spawn(OakBoat.class));
        tap(Direction.FORWARD);
        ticks(10);
        assertVelocity(boat, 0, 0);
        assertTrue(used.isEmpty());
    }

    @Test
    void theCooldownIsShared() {
        install(1);
        OakBoat boat = ride(spawn(OakBoat.class));
        space(JumpPressEvent.Where.BOAT);
        boat.removePassenger(player);
        ride(saddled(Horse.class));
        tap(Direction.FORWARD);
        assertEquals(1, used.size());
    }

    @Test
    void noTurboWithoutTheRune() {
        OakBoat boat = ride(spawn(OakBoat.class));
        space(JumpPressEvent.Where.BOAT);
        ticks(10);
        assertVelocity(boat, 0, 0);
        assertTrue(used.isEmpty());
    }
}
