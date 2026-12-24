package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.weapons.ShotWeapon;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Firework;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Projectile;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.FireworkExplodeEvent;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.ArrowMock;
import org.mockbukkit.mockbukkit.entity.EntityMock;
import org.mockbukkit.mockbukkit.entity.FireworkMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.entity.ZombieMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Multishot and Homing on firework rockets (docs/jobs/combat-archery/fireworks-multishot-homing.md). */
class CrossbowMultishotHomingTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private WorldMock world;
    /** Every projectile of the test, the copies included. */
    private final List<Projectile> projectiles = new ArrayList<>();

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        // MockBukkit SKIPS a test on what it lacks: the player joins before the plugin loads (no getVirtualHost for
        // the pack join listener), in a world that has populators (Custom ores) and a block ray trace (Homing).
        world = new WorldMock() {
            private final List<BlockPopulator> populators = new ArrayList<>();

            @Override
            public List<BlockPopulator> getPopulators() {
                return populators;
            }

            @Override
            public RayTraceResult rayTraceBlocks(
                    Location start, Vector direction, double range, FluidCollisionMode fluids, boolean passable) {
                return null;
            }
        };
        server.addWorld(world);
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        player.teleport(new Location(world, 0, 64, 0));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    /** MockBukkit cannot copy an entity: this rocket copies itself like the server (item, data, motion). */
    private final class Rocket extends FireworkMock {
        private Rocket() {
            super(CrossbowMultishotHomingTest.this.server, UUID.randomUUID());
        }

        @Override
        public Entity copy(Location location) {
            Rocket copy = add(new Rocket(), location);
            copy.setFireworkMeta(getFireworkMeta());
            copy.setShotAtAngle(isShotAtAngle());
            getPersistentDataContainer().copyTo(copy.getPersistentDataContainer(), true);
            copy.setVelocity(getVelocity());
            return copy;
        }
    }

    private final class Bolt extends ArrowMock {
        private Bolt() {
            super(CrossbowMultishotHomingTest.this.server, UUID.randomUUID());
        }

        @Override
        public Entity copy(Location location) {
            Bolt copy = add(new Bolt(), location);
            getPersistentDataContainer().copyTo(copy.getPersistentDataContainer(), true);
            copy.setVelocity(getVelocity());
            return copy;
        }

        @Override
        public boolean isInBlock() {
            return false;
        }
    }

    private <T extends Entity> T add(T entity, Location location) {
        ((EntityMock) entity).setLocation(location);
        server.registerEntity((EntityMock) entity);
        if (entity instanceof Projectile projectile) {
            projectile.setShooter(player);
            projectiles.add(projectile);
        }
        return entity;
    }

    /** Puts a Siege Crossbow in the hand, with each rune at its rank. */
    private ItemStack hold(Object... runesAndRanks) {
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        ToolLoadout loadout = plugin.context().get(ToolLoadout.class);
        ItemStack stack = items.create(items.get("siege_crossbow"), 1);
        for (int i = 0; i < runesAndRanks.length; i += 2) {
            var rune = plugin.context().get(RuneRegistry.class).get((String) runesAndRanks[i]);
            assertEquals(ToolLoadout.Result.INSTALLED, loadout.install(stack, rune, (int) runesAndRanks[i + 1]));
        }
        player.getInventory().setItemInMainHand(stack);
        plugin.context().get(ActiveEffects.class).refresh(player);
        return stack;
    }

    private static FireworkMeta stars() {
        FireworkMeta meta = (FireworkMeta) new ItemStack(Material.FIREWORK_ROCKET).getItemMeta();
        meta.addEffect(FireworkEffect.builder().withColor(Color.RED).with(FireworkEffect.Type.STAR).build());
        meta.setPower(2);
        return meta;
    }

    private Rocket rocket() {
        Rocket rocket = add(new Rocket(), player.getLocation().add(0, 1.5, 0));
        rocket.setFireworkMeta(stars());
        rocket.setShotAtAngle(true);
        rocket.setVelocity(new Vector(0, 0, 1.6));
        return rocket;
    }

    private Bolt bolt() {
        Bolt bolt = add(new Bolt(), player.getLocation().add(0, 1.5, 0));
        bolt.setVelocity(new Vector(0, 0, 3));
        return bolt;
    }

    private <T extends Projectile> T shoot(T projectile) {
        server.getPluginManager().callEvent(new EntityShootBowEvent(
                player, player.getInventory().getItemInMainHand(), null, projectile, EquipmentSlot.HAND, 1f, false));
        return projectile;
    }

    private ZombieMock zombie(double x, double z) {
        ZombieMock zombie = new ZombieMock(server, UUID.randomUUID());
        return add(zombie, new Location(world, x, 64.5, z));
    }

    /** Which mob a projectile flies straight at, or null. */
    private ZombieMock aimedAt(Projectile projectile, List<ZombieMock> mobs) {
        for (ZombieMock mob : mobs) {
            Vector to = mob.getBoundingBox().getCenter().subtract(projectile.getLocation().toVector());
            if (to.angle(projectile.getVelocity()) < 1e-3) {
                return mob;
            }
        }
        return null;
    }

    private static DamageSource source(DamageType type, Entity direct, Entity causing) {
        return DamageSource.builder(type).withDirectEntity(direct).withCausingEntity(causing).build();
    }

    /** What the server leaves on a mob a rocket just hurt. */
    private void hurtBy(LivingEntity mob, Firework rocket) {
        mob.setLastDamageCause(new EntityDamageByEntityEvent(
                rocket, mob, DamageCause.ENTITY_EXPLOSION, source(DamageType.FIREWORKS, rocket, player), 9));
        mob.setNoDamageTicks(20);
    }

    private void explode(Firework rocket) {
        server.getPluginManager().callEvent(new FireworkExplodeEvent(rocket));
    }

    @Test
    void multishotGivesOnePlusRankRocketsEachWithTheFullEffects() {
        hold("multishot", 2, "damage", 1);
        Rocket base = shoot(rocket());

        assertEquals(3, projectiles.size());
        ShotWeapon shots = plugin.context().get(ShotWeapon.class);
        for (Projectile projectile : projectiles) {
            Firework rocket = (Firework) projectile;
            assertEquals(base.getFireworkMeta(), rocket.getFireworkMeta());
            assertEquals(shots.weaponOf(base).orElseThrow(), shots.weaponOf(rocket).orElseThrow());
            assertEquals(shots.damageOf(base).orElseThrow(), shots.damageOf(rocket).orElseThrow());
            assertEquals(player, rocket.getShooter());
            assertEquals(1.6, rocket.getVelocity().length(), 1e-9);
        }
        assertCone(base, 2);
    }

    @Test
    void theBoltsFillARoundConeAroundTheBaseOne() {
        hold("multishot", 6);
        Bolt base = shoot(bolt());

        assertCone(base, 6);
    }

    /** The base shot is unchanged; the extra ones spiral around it, in height too. */
    private void assertCone(Projectile base, int extra) {
        assertEquals(new Vector(0, 0, base instanceof Firework ? 1.6 : 3), base.getVelocity());
        double step = plugin.context()
                .config()
                .runeNumber("multishot", "spread-degrees")
                .orElseThrow();
        double degrees = com.alfgoto.rune.gameplay.weapons.Multishot.coneDegrees(extra, step, 2);
        List<Double> off = projectiles.stream()
                .filter(shot -> shot != base)
                .map(shot -> Math.toDegrees((double) base.getVelocity().angle(shot.getVelocity())))
                .sorted()
                .toList();
        assertEquals(extra, off.size());
        for (int i = 0; i < extra; i++) {
            assertEquals(degrees * Math.sqrt((i + 1.0) / extra), off.get(i), 1e-2);
        }
        assertTrue(projectiles.stream().anyMatch(shot -> Math.abs(shot.getVelocity().getY()) > 1e-3), "height");
    }

    @Test
    void everyRocketOfAShotCounts() {
        hold("multishot", 1);
        ZombieMock mob = zombie(0, 3);
        Rocket first = shoot(rocket());
        Firework second = (Firework) projectiles.getLast();

        hurtBy(mob, first);
        hurtBy(player, first);
        explode(second);

        assertEquals(0, mob.getNoDamageTicks());
        assertEquals(20, player.getNoDamageTicks(), "the shooter is never hurt more");
    }

    @Test
    void rocketsOfAnotherShotKeepTheNoDamageTime() {
        hold("multishot", 1);
        ZombieMock mob = zombie(0, 3);
        Rocket first = shoot(rocket());
        Rocket other = shoot(rocket());

        hurtBy(mob, first);
        explode(other);

        assertEquals(20, mob.getNoDamageTicks());
    }

    @Test
    void homingSteersTheRocketsOnDifferentMobs() {
        hold("homing", 1, "multishot", 1);
        List<ZombieMock> mobs = List.of(zombie(1, 10), zombie(2, 10));
        shoot(rocket());
        server.getScheduler().performTicks(20);

        assertEquals(2, projectiles.stream().filter(p -> p instanceof Firework).count());
        List<ZombieMock> aimed = projectiles.stream()
                .filter(p -> p instanceof Firework)
                .map(p -> aimedAt(p, mobs))
                .toList();
        assertTrue(aimed.containsAll(mobs), aimed.toString());
    }

    @Test
    void homingLeavesABoostRocketAlone() {
        hold("homing", 1);
        zombie(1, 10);
        shoot(bolt());
        Rocket boost = rocket(); // never shot by the crossbow (a gliding rocket)
        server.getScheduler().performTicks(5);

        assertEquals(new Vector(0, 0, 1.6), boost.getVelocity());
    }

    @Test
    void boltsStillMultiplyAndHome() {
        hold("homing", 1, "multishot", 1);
        List<ZombieMock> mobs = List.of(zombie(1, 10), zombie(2, 10));
        shoot(bolt());
        server.getScheduler().performTicks(20);

        assertEquals(2, projectiles.size());
        assertEquals(
                AbstractArrow.PickupStatus.DISALLOWED, ((AbstractArrow) projectiles.getLast()).getPickupStatus());
        assertTrue(projectiles.stream().map(p -> aimedAt(p, mobs)).toList().containsAll(mobs));
    }
}
