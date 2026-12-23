package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.weapons.CopyShotEvent;
import com.alfgoto.rune.gameplay.weapons.HomingListener;
import com.alfgoto.rune.gameplay.weapons.LaserShot;
import com.alfgoto.rune.gameplay.weapons.ShotWeapon;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponCopy;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.damage.DamageSource;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.ArrowMock;
import org.mockbukkit.mockbukkit.entity.CowMock;
import org.mockbukkit.mockbukkit.entity.ZombieMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** What a bow-like turret shoots: arrows, beams, a wand's beam (docs/jobs/combat-archery/turret-laser.md). */
class TurretShotsTest {

    private static final Vector PUSH = new Vector(1, 0.4, 1);

    private ServerMock server;
    private RunePlugin plugin;
    private WorldMock world;
    private ItemRegistry items;
    private Player owner;
    private Location spot;
    private final Shots seen = new Shots();

    /** The shots of the turret: what each copy shot was, and the looks played. */
    public static final class Shots implements Listener {
        final List<CopyShotEvent> copies = new ArrayList<>();
        final List<String> effects = new ArrayList<>();

        @EventHandler
        public void onShot(CopyShotEvent event) {
            copies.add(event);
        }

        @EventHandler
        public void onEffect(EffectUsedEvent event) {
            effects.add(event.effectId());
        }

        List<AbstractArrow> arrows() {
            return copies.stream().map(CopyShotEvent::arrow).filter(arrow -> arrow != null).toList();
        }
    }

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        // MockBukkit SKIPS a test on what it lacks: it has no getVirtualHost for the pack join listener.
        PlayerJoinEvent.getHandlerList().unregister(plugin);
        // MockBukkit has no block ray trace: here nothing stops a beam or a line of sight.
        world = new WorldMock() {
            @Override
            public RayTraceResult rayTraceBlocks(
                    Location start, Vector direction, double range, FluidCollisionMode fluids, boolean passable) {
                return null;
            }

            // Its arrows cannot say if they are in a block, which Homing asks every tick.
            @Override
            public Arrow spawnArrow(Location location, Vector direction, float speed, float spread) {
                ArrowMock arrow = new ArrowMock(server, UUID.randomUUID()) {
                    @Override
                    public boolean isInBlock() {
                        return false;
                    }
                };
                arrow.setLocation(location);
                arrow.setVelocity(direction.clone().normalize().multiply(speed));
                server.registerEntity(arrow);
                return arrow;
            }
        };
        world.setName("turret");
        server.addWorld(world);
        items = plugin.context().get(ItemRegistry.class);
        owner = server.addPlayer();
        owner.teleport(new Location(world, 0.5, 70, -30));
        spot = new Location(world, 0.5, 70, 0.5);
        server.getPluginManager().registerEvents(seen, plugin);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private TurretShots turret() {
        return new TurretShots(
                plugin.context().get(WeaponCopies.class),
                new ShotWeapon(plugin),
                plugin.context().get(LaserShot.class),
                plugin.context().get(HomingListener.class),
                16,
                3,
                1.6);
    }

    /** A copy of the weapon {@code id} with extra effect sources (Runes). */
    private WeaponCopy copy(String id, Stacking.Source... runes) {
        var stack = items.create(items.get(id), 1);
        List<Stacking.Source> sources = new ArrayList<>(plugin.context().get(ToolLoadout.class).sources(stack));
        sources.addAll(List.of(runes));
        return plugin.context().get(WeaponCopies.class).copyOf(stack, sources).orElseThrow();
    }

    private boolean fire(WeaponCopy copy) {
        CopyShotPlan plan = TurretModule.planOf(plugin.context().config(), items, copy);
        return turret().fire(owner, spot, copy, plan);
    }

    private static Stacking.Source rune(String effect, double value) {
        return new Stacking.Source(effect, value);
    }

    /** A zombie in sight that loses health and is pushed by a hit (MockBukkit cannot damage with a DamageSource). */
    private ZombieMock zombie(double x, double z) {
        ZombieMock zombie = new ZombieMock(server, UUID.randomUUID()) {
            @Override
            public void damage(double amount, DamageSource source) {
                setHealth(Math.max(0, getHealth() - amount));
                setVelocity(PUSH.clone());
            }

            @Override
            public boolean hasLineOfSight(Location location) {
                return true;
            }
        };
        zombie.setLocation(spot.clone().add(x, 0, z));
        server.registerEntity(zombie);
        return zombie;
    }

    private static boolean hurt(ZombieMock zombie) {
        return zombie.getHealth() < zombie.getMaxHealth();
    }

    @Test
    void aLaserBowShootsABeamAndNoArrow() {
        ZombieMock zombie = zombie(8, 0);

        assertTrue(fire(copy("test_bow", rune("laser", 1))));

        assertTrue(hurt(zombie));
        assertEquals(List.of(), seen.arrows());
        assertEquals(1, seen.copies.size()); // Weapon Traits hear the beam
        assertTrue(seen.effects.contains("laser"));
    }

    @Test
    void aLaserCrossbowShootsABeamToo() {
        ZombieMock zombie = zombie(0, 8);

        assertTrue(fire(copy("test_crossbow", rune("laser", 1))));

        assertTrue(hurt(zombie));
        assertEquals(List.of(), seen.arrows());
    }

    @Test
    void aTurretBeamNeverPushesAndOnlyHurtsHostileMobs() {
        ZombieMock zombie = zombie(8, 0);
        CowMock cow = new CowMock(server, UUID.randomUUID()) {
            @Override
            public void damage(double amount, DamageSource source) {
                setHealth(Math.max(0, getHealth() - amount));
            }
        };
        cow.setLocation(spot.clone().add(4, 0, 0));
        server.registerEntity(cow);

        fire(copy("test_bow", rune("laser", 1)));

        assertTrue(hurt(zombie));
        assertEquals(new Vector(0, 0, 0), zombie.getVelocity());
        assertEquals(cow.getMaxHealth(), cow.getHealth());
    }

    @Test
    void aLaserTurretOnlyPicksMobsTheBeamCanReach() {
        ZombieMock far = zombie(15.8, 0); // in the turret's 16 blocks, past the 15 of Rank 1

        assertFalse(fire(copy("test_bow", rune("laser", 1))));
        assertFalse(hurt(far));
        assertEquals(List.of(), seen.copies);

        assertTrue(fire(copy("test_bow", rune("laser", 2))));
        assertTrue(hurt(far));
    }

    @Test
    void multishotLaserBeamsGoAtDifferentMobs() {
        List<ZombieMock> zombies = List.of(zombie(8, 0), zombie(-8, 0), zombie(0, 8), zombie(0, -8));

        fire(copy("test_bow", rune("laser", 1), rune("multishot", 2)));

        assertEquals(3, seen.copies.size());
        assertEquals(3, zombies.stream().filter(TurretShotsTest::hurt).count());
    }

    @Test
    void aWandTurretShootsItsOwnBeamAtOneMob() {
        WeaponCopy wand = copy("adept_wand", rune("laser", 4), rune("multishot", 3));
        CopyShotPlan plan = TurretModule.planOf(plugin.context().config(), items, wand);
        assertEquals(30, plan.range(), 1e-9);
        assertEquals(1.25, plan.perSecond(), 1e-9);
        List<ZombieMock> zombies = List.of(zombie(8, 0), zombie(-8, 0));

        assertTrue(fire(wand));

        assertEquals(1, zombies.stream().filter(TurretShotsTest::hurt).count());
        assertEquals(List.of(), seen.arrows());
        assertTrue(seen.effects.contains("wand_laser_uncommon"));
    }

    @Test
    void aBowLikeTurretShotNeverPlaysTheSwordSlash() {
        zombie(8, 0);

        assertTrue(fire(copy("test_bow")));
        assertEquals(List.of(TurretShots.ARROW_LOOK), seen.effects);

        seen.effects.clear();
        assertTrue(fire(copy("test_crossbow", rune("laser", 1))));
        assertTrue(fire(copy("adept_wand")));

        assertEquals(List.of("laser", "wand_laser_uncommon"), seen.effects);
    }

    @Test
    void aSwordTurretHitStillPlaysTheSlash() {
        zombie(3, 0);

        assertTrue(TurretModule.swing(
                plugin.context().get(WeaponCopies.class), owner, spot, copy("test_sword"), 4));

        assertTrue(seen.effects.contains(TurretModule.ID));
    }

    @Test
    void aSwordTurretHasNoShot() {
        assertNull(TurretModule.planOf(plugin.context().config(), items, copy("test_sword")));
    }

    @Test
    void turretArrowsWithoutTheseRunesAreUnchanged() {
        ZombieMock zombie = zombie(8, 0);

        fire(copy("test_bow"));

        AbstractArrow arrow = seen.arrows().get(0);
        Vector velocity = arrow.getVelocity();
        assertEquals(1, seen.arrows().size());
        assertEquals(3, velocity.length(), 1e-3);
        zombie.setLocation(spot.clone().add(8, 0, 4));
        plugin.context().get(HomingListener.class).tick(owner);
        assertEquals(velocity, arrow.getVelocity());
        assertFalse(seen.effects.contains("laser"));
    }

    @Test
    void turretArrowsBendWithHoming() {
        ZombieMock zombie = zombie(8, 0);
        fire(copy("test_bow", rune("homing", 1)));
        AbstractArrow arrow = seen.arrows().get(0);
        Vector before = arrow.getVelocity();

        zombie.setLocation(spot.clone().add(8, 0, 4)); // the mob walks aside
        plugin.context().get(HomingListener.class).tick(owner);

        assertTrue(arrow.getVelocity().getZ() > before.getZ() + 0.05, "bent towards +z: " + arrow.getVelocity());
    }
}
