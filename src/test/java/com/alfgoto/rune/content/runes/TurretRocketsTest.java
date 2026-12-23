package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.weapons.Burning;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.FireworkEffect;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Firework;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.FireworkExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.CrossbowMeta;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.CowMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.entity.ZombieMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** A crossbow turret shooting firework rockets (docs/jobs/combat-archery/turret-fireworks.md). */
class TurretRocketsTest {

    /** The vanilla damage of one rocket hit, after stars and distance. */
    private static final double VANILLA = 9;

    private ServerMock server;
    private RunePlugin plugin;
    private WorldMock world;
    private ItemRegistry items;
    private PlayerMock player;
    private final List<JobActionEvent> kills = new ArrayList<>();
    private final List<String> looks = new ArrayList<>();

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        // MockBukkit SKIPS a test on what it lacks: the player joins before the plugin loads (no getVirtualHost for
        // the pack join listener), in a world that has populators and no block ray trace.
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
        world.setName("turret");
        server.addWorld(world);
        player = new PlayerMock(server, "owner") {
            @Override
            public RayTraceResult rayTraceBlocks(double range) {
                return null; // looks at no block: the turret goes at the feet
            }
        };
        server.addPlayer(player);
        player.teleport(new Location(world, 0.5, 70, 0.5));
        plugin = MockBukkit.load(RunePlugin.class);
        items = plugin.context().get(ItemRegistry.class);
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

        @EventHandler
        public void onEffect(EffectUsedEvent event) {
            looks.add(event.effectId());
        }
    }

    /** MockBukkit has no damage from a source without an entity: this mob only remembers what hurt it. */
    private final class Target extends ZombieMock {
        private final List<DamageType> taken = new ArrayList<>();
        private double lastDamage;

        private Target() {
            super(TurretRocketsTest.this.server, UUID.randomUUID());
        }

        @Override
        public void damage(double amount, DamageSource source) {
            taken.add(source.getDamageType());
        }

        @Override
        public boolean hasLineOfSight(Location location) {
            return true;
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

    private Target zombie(double x, double z) {
        Target zombie = new Target();
        zombie.setLocation(new Location(world, 0.5 + x, 70, 0.5 + z));
        server.registerEntity(zombie);
        return zombie;
    }

    private static ItemStack rocket(int power, int amount) {
        ItemStack rocket = new ItemStack(Material.FIREWORK_ROCKET, amount);
        FireworkMeta meta = (FireworkMeta) rocket.getItemMeta();
        meta.setPower(power);
        meta.addEffect(FireworkEffect.builder().withColor(org.bukkit.Color.RED).build());
        rocket.setItemMeta(meta);
        return rocket;
    }

    /** Puts the crossbow {@code id} in the hand, with the Turret and each of {@code runes} at Rank 1. */
    private ItemStack hold(String id, String... runes) {
        ItemStack stack = items.create(items.get(id), 1);
        List<String> all = new ArrayList<>(List.of("turret"));
        all.addAll(List.of(runes));
        for (String rune : all) {
            assertEquals(
                    ToolLoadout.Result.INSTALLED,
                    plugin.context()
                            .get(ToolLoadout.class)
                            .install(stack, plugin.context().get(RuneRegistry.class).get(rune), 1),
                    rune);
        }
        hand(stack);
        return stack;
    }

    private void hand(ItemStack stack) {
        player.getInventory().setItemInMainHand(stack);
        plugin.context().get(ActiveEffects.class).refresh(player);
    }

    private static void load(ItemStack crossbow, ItemStack ammo) {
        CrossbowMeta meta = (CrossbowMeta) crossbow.getItemMeta();
        meta.setChargedProjectiles(List.of(ammo));
        crossbow.setItemMeta(meta);
    }

    private static List<ItemStack> loaded(ItemStack crossbow) {
        return ((CrossbowMeta) crossbow.getItemMeta()).getChargedProjectiles();
    }

    /** Sneak + right-click in the air with the main hand, as the server fires it. */
    private PlayerInteractEvent click() {
        server.getScheduler().performOneTick(); // one click per tick
        player.setSneaking(true);
        var event = new PlayerInteractEvent(
                player,
                Action.RIGHT_CLICK_AIR,
                player.getInventory().getItemInMainHand(),
                null,
                null,
                EquipmentSlot.HAND);
        server.getPluginManager().callEvent(event);
        return event;
    }

    private List<Firework> rockets() {
        return List.copyOf(world.getEntitiesByClass(Firework.class));
    }

    /** Places the turret and waits for its first shot. */
    private List<Firework> shoot() {
        click();
        server.getScheduler().performTicks(2);
        return rockets();
    }

    private EntityDamageByEntityEvent explode(Firework rocket, Entity victim) {
        DamageSource source = DamageSource.builder(DamageType.FIREWORKS)
                .withCausingEntity(player)
                .withDirectEntity(rocket)
                .build();
        var event = new EntityDamageByEntityEvent(rocket, victim, DamageCause.ENTITY_EXPLOSION, source, VANILLA);
        server.getPluginManager().callEvent(event);
        return event;
    }

    @Test
    void theLoadedRocketComesFirstThenTheOffHandThenBolts() {
        ItemStack crossbow = items.create(items.get("iron_crossbow"), 1);
        ItemStack air = new ItemStack(Material.AIR);
        assertNull(CopyShotPlan.rocketOf(crossbow, air));
        assertEquals(rocket(2, 1), CopyShotPlan.rocketOf(crossbow, rocket(2, 8)));
        load(crossbow, new ItemStack(Material.ARROW));
        assertNull(CopyShotPlan.rocketOf(crossbow, air));
        assertEquals(rocket(2, 1), CopyShotPlan.rocketOf(crossbow, rocket(2, 8)));
        load(crossbow, rocket(3, 1));
        assertEquals(rocket(3, 1), CopyShotPlan.rocketOf(crossbow, rocket(2, 8)));
        assertNull(CopyShotPlan.rocketOf(items.create(items.get("test_bow"), 1), rocket(2, 8)));
    }

    @Test
    void theTurretShootsTheOffHandRocketAndUsesNone() {
        hold("iron_crossbow");
        player.getInventory().setItemInOffHand(rocket(2, 8));
        zombie(8, 0);

        List<Firework> shot = shoot();

        assertEquals(1, shot.size());
        assertEquals(rocket(2, 1).getItemMeta(), shot.getFirst().getFireworkMeta());
        assertTrue(shot.getFirst().isShotAtAngle());
        assertTrue(shot.getFirst().getVelocity().getX() > 1, "straight at the mob");
        assertEquals(rocket(2, 8), player.getInventory().getItemInOffHand());
        assertTrue(looks.contains(TurretShots.ROCKET_LOOK));
        server.getScheduler().performTicks(100);
        assertTrue(rockets().size() > 1, "it goes on shooting");
        assertEquals(rocket(2, 8), player.getInventory().getItemInOffHand());
    }

    @Test
    void theTurretClickNeverFiresTheLoadedRocket() {
        ItemStack crossbow = hold("iron_crossbow");
        load(crossbow, rocket(3, 1));
        hand(crossbow);
        zombie(8, 0);

        assertEquals(Event.Result.DENY, click().useItemInHand()); // placed
        server.getScheduler().performTicks(2);
        assertEquals(rocket(3, 1).getItemMeta(), rockets().getFirst().getFireworkMeta());
        assertEquals(List.of(rocket(3, 1)), loaded(player.getInventory().getItemInMainHand()));

        assertEquals(Event.Result.DENY, click().useItemInHand()); // removed
        // The next click is on cooldown: the crossbow shoots as usual.
        assertNotEquals(Event.Result.DENY, click().useItemInHand());
    }

    @Test
    void aLoadedBoltStillFiresOnTheClick() {
        ItemStack crossbow = hold("iron_crossbow");
        load(crossbow, new ItemStack(Material.ARROW));
        hand(crossbow);

        assertNotEquals(Event.Result.DENY, click().useItemInHand());
    }

    @Test
    void damageWitherFireAndXpComeFromTheTurretsCrossbowAfterASwap() {
        ItemStack crossbow = hold("siege_crossbow", "damage", "wither", "fire_aspect"); // 12 x 1.2
        player.getInventory().setItemInOffHand(rocket(1, 3));
        Target mob = zombie(8, 0);
        Firework shot = shoot().getFirst();
        hand(items.create(items.get("test_sword"), 1));

        assertEquals(VANILLA * 1.44, explode(shot, mob).getDamage(), 1e-9);
        assertTrue(plugin.context().get(Burning.class).isBurning(mob));
        server.getScheduler().performTicks(20);
        assertTrue(mob.taken.contains(DamageType.ON_FIRE), "fire");
        assertTrue(mob.taken.contains(DamageType.MAGIC), "wither");

        DamageSource source = DamageSource.builder(DamageType.FIREWORKS)
                .withCausingEntity(player)
                .withDirectEntity(shot)
                .build();
        mob.setLastDamageCause(
                new EntityDamageByEntityEvent(shot, mob, DamageCause.ENTITY_EXPLOSION, source, VANILLA));
        mob.setKiller(player);
        server.getPluginManager().callEvent(new EntityDeathEvent(mob, source, new ArrayList<>()));
        assertEquals("archery", kills.getFirst().job().id());
        assertEquals(crossbow.getItemMeta(), kills.getFirst().tool().getItemMeta());
    }

    @Test
    void theBlastOnlyHurtsHostileMobs() {
        hold("iron_crossbow");
        player.getInventory().setItemInOffHand(rocket(1, 3));
        zombie(8, 0);
        Firework shot = shoot().getFirst();
        CowMock cow = new CowMock(server, UUID.randomUUID());
        server.registerEntity(cow);

        assertTrue(explode(shot, player).isCancelled());
        assertTrue(explode(shot, cow).isCancelled());
    }

    @Test
    void multishotShootsOneRocketPerDifferentMob() {
        hold("iron_crossbow", "multishot");
        player.getInventory().setItemInOffHand(rocket(1, 3));
        zombie(8, 0);
        zombie(-8, 0);

        List<Firework> shot = shoot();

        assertEquals(2, shot.size());
        assertTrue(shot.get(0).getVelocity().getX() * shot.get(1).getVelocity().getX() < 0, "one each way");

        // Both blasts reach this mob: the second one counts too.
        Target near = zombie(1, 0);
        DamageSource source = DamageSource.builder(DamageType.FIREWORKS)
                .withCausingEntity(player)
                .withDirectEntity(shot.get(0))
                .build();
        near.setLastDamageCause(new EntityDamageByEntityEvent(
                shot.get(0), near, DamageCause.ENTITY_EXPLOSION, source, VANILLA));
        near.setNoDamageTicks(20);
        server.getPluginManager().callEvent(new FireworkExplodeEvent(shot.get(1)));
        assertEquals(0, near.getNoDamageTicks());
    }

    @Test
    void aLaserCrossbowShootsBeamsNotRockets() {
        hold("iron_crossbow", "laser");
        player.getInventory().setItemInOffHand(rocket(1, 3));
        zombie(8, 0);

        assertEquals(List.of(), shoot());
        assertTrue(looks.contains(LaserRuneModule.ID));
    }

    @Test
    void theHeldCrossbowsHomingNeverSteersTheTurretsRockets() {
        hold("iron_crossbow");
        player.getInventory().setItemInOffHand(rocket(1, 3));
        Target mob = zombie(8, 0);
        Firework shot = shoot().getFirst();
        Vector velocity = shot.getVelocity();

        hold("siege_crossbow", "homing");
        mob.setLocation(new Location(world, 8.5, 70, 2)); // the mob walks a bit aside, still in the Homing cone
        Firework own = world.spawn(player.getLocation(), Firework.class);
        own.setShooter(player);
        own.setVelocity(new Vector(1, 0, 0));
        server.getPluginManager()
                .callEvent(new EntityShootBowEvent(
                        player,
                        player.getInventory().getItemInMainHand(),
                        null,
                        own,
                        EquipmentSlot.HAND,
                        1f,
                        false));
        server.getScheduler().performTicks(2);

        assertNotEquals(new Vector(1, 0, 0), own.getVelocity()); // Homing is on
        assertEquals(velocity, shot.getVelocity());
    }
}
