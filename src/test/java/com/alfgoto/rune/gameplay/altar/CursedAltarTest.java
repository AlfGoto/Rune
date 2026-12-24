package com.alfgoto.rune.gameplay.altar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.gameplay.combat.RewardlessMobs;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import org.bukkit.Difficulty;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** The Cursed Altar (docs/cursed-runes/cursed-altar.md). */
class CursedAltarTest {

    private final List<BlockPopulator> populators = new ArrayList<>();
    private final List<PlayerMock> rewarded = new ArrayList<>();
    private final List<Mob> kept = new ArrayList<>();
    private ServerMock server;
    private WorldMock world;
    private PlayerMock player;
    /** Joined before the plugin loads (MockBukkit has no getVirtualHost for the pack join listener). */
    private final List<PlayerMock> others = new ArrayList<>();

    private CursedAltars altars;
    private double danger = 30;

    /** Flat ground: every column has its surface at y 5. */
    private final AltarSpots flat = new AltarSpots() {
        @Override
        public Optional<Location> surface(World in, int x, int z) {
            return Optional.of(new Location(in, x + 0.5, 5, z + 0.5));
        }

        @Override
        public Optional<Location> near(Location around) {
            return Optional.of(around.clone());
        }
    };

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        world = new WorldMock() {
            @Override
            public List<BlockPopulator> getPopulators() {
                return populators;
            }
        };
        server.addWorld(world);
        player = join();
        for (int i = 0; i < 3; i++) {
            others.add(join());
        }
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        AltarSettings settings =
                AltarSettings.load(plugin.getConfig().getConfigurationSection("cursed-altar"));
        altars = new CursedAltars(
                settings,
                location -> danger,
                flat,
                new AttributeLayers(plugin),
                who -> rewarded.add((PlayerMock) who),
                kept::add,
                new Random(1) {
                    @Override
                    public double nextDouble() {
                        return 0.1; // under the 1 night in 4
                    }
                });
        plugin.getServer().getPluginManager().registerEvents(new AltarListener(altars), plugin);
        world.setTime(14000);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private PlayerMock join() {
        PlayerMock joined = server.addPlayer();
        joined.teleport(new Location(world, 0, 5, 0));
        return joined;
    }

    private CursedAltar altar() {
        return altars.appear(new Location(world, 2, 5, 2));
    }

    private static List<Mob> mobs(CursedAltar altar) {
        return altar.mobs.values().stream().map(CursedAltar.WaveMob::mob).toList();
    }

    private void kill(CursedAltar altar) {
        mobs(altar).forEach(mob -> mob.setHealth(0));
    }

    @Test
    void appearsOnlyAtNightFromDangerThirtyAndIsGoneAtDawn() {
        world.setTime(6000);
        altars.tryAppear(player);
        assertTrue(altars.in(world).isEmpty(), "not by day");

        world.setTime(14000);
        danger = 29.9;
        altars.tryAppear(player);
        assertTrue(altars.in(world).isEmpty(), "not under Danger Level 30");

        danger = 30;
        altars.tryAppear(player);
        CursedAltar altar = altars.in(world).orElseThrow();
        double distance = altar.spot.distance(player.getLocation());
        assertTrue(distance >= 15 && distance <= 33, "near the player: " + distance);

        List<Entity> model = List.copyOf(altar.model);
        world.setTime(23500);
        altars.tick();
        assertTrue(altars.in(world).isEmpty(), "gone at dawn");
        assertTrue(model.stream().noneMatch(Entity::isValid));
    }

    @Test
    void costsHalfTheHealthAndWakesThreeWaves() {
        CursedAltar altar = altar();
        altars.pay(altar, player);
        assertEquals(10, player.getHealth());
        for (int wave = 1; wave <= 3; wave++) {
            assertEquals(wave, altar.wave);
            assertFalse(altar.mobs.isEmpty());
            altars.tick();
            assertEquals(wave, altar.wave, "not before the wave is dead");
            assertTrue(rewarded.isEmpty());
            kill(altar);
            altars.tick();
        }
        assertEquals(List.of(player), rewarded);
        assertTrue(altars.in(world).isEmpty());
    }

    @Test
    void aPlayerTooWeakPaysNothing() {
        CursedAltar altar = altar();
        player.setHealth(10);
        altars.pay(altar, player);
        assertEquals(10, player.getHealth());
        assertFalse(altar.fighting());
    }

    @Test
    void onlyLivingPayersGetACache() {
        CursedAltar altar = altar();
        PlayerMock friend = others.get(0);
        PlayerMock dead = others.get(1);
        PlayerMock watcher = others.get(2);
        altars.pay(altar, player);
        altars.pay(altar, player);
        assertEquals(10, player.getHealth(), "pays once");
        altars.pay(altar, friend);
        altars.pay(altar, dead);
        dead.setHealth(0);
        for (int wave = 1; wave <= 3; wave++) {
            kill(altar);
            altars.tick();
        }
        assertEquals(List.of(player, friend), rewarded);
        assertFalse(rewarded.contains(watcher));
    }

    @Test
    void nobodyCanJoinOnTheLastWave() {
        CursedAltar altar = altar();
        altars.pay(altar, player);
        for (int wave = 1; wave < 3; wave++) {
            kill(altar);
            altars.tick();
        }
        PlayerMock late = others.get(0);
        altars.pay(altar, late);
        assertEquals(20, late.getHealth());
    }

    @Test
    void breaksWhenEveryoneIsGone() {
        CursedAltar altar = altar();
        altars.pay(altar, player);
        List<Mob> wave = mobs(altar);
        player.teleport(new Location(world, 200, 5, 200));
        altars.tick();
        assertTrue(altars.in(world).isEmpty());
        assertTrue(rewarded.isEmpty());
        assertTrue(wave.stream().noneMatch(Entity::isValid), "its mobs go with it");
    }

    @Test
    void breaksOnPeaceful() {
        CursedAltar altar = altar();
        world.setDifficulty(Difficulty.PEACEFUL);
        altars.pay(altar, player);
        assertTrue(altars.in(world).isEmpty());
        assertTrue(rewarded.isEmpty());
    }

    @Test
    void itsMobsGetTheDangerLevelBoostAndTheirOwn() {
        CursedAltar altar = altar();
        altars.pay(altar, player);
        for (Mob mob : mobs(altar)) {
            AttributeInstance health = mob.getAttribute(Attribute.MAX_HEALTH);
            assertNotNull(health.getModifier(new NamespacedKey("rune", "danger_boost")), "from the Danger Level");
            assertNotNull(health.getModifier(new NamespacedKey("rune", "cursed_altar")), "the altar's own");
            assertEquals(health.getValue(), mob.getHealth(), 1e-6, "spawns at full health");
        }
    }

    @Test
    void itsMobsNeverDespawn() {
        CursedAltar altar = altar();
        altars.pay(altar, player);
        assertEquals(Set.copyOf(mobs(altar)), Set.copyOf(kept));
    }

    @Test
    void itsMobsDropNothing() {
        CursedAltar altar = altar();
        altars.pay(altar, player);
        Mob mob = mobs(altar).get(0);
        assertTrue(RewardlessMobs.isRewardless(mob));
        EntityDeathEvent event = death(mob);
        server.getPluginManager().callEvent(event);
        assertTrue(event.getDrops().isEmpty());
        assertEquals(0, event.getDroppedExp());
    }

    @Test
    void itsMobsGiveNoJobXpSoNoCache() {
        List<JobActionEvent> actions = new ArrayList<>();
        server.getPluginManager()
                .registerEvents(
                        new Listener() {
                            @EventHandler
                            public void on(JobActionEvent event) {
                                actions.add(event);
                            }
                        },
                        server.getPluginManager().getPlugin("Rune"));
        player.getInventory().setItemInMainHand(new ItemStack(Material.WOODEN_SWORD));
        CursedAltar altar = altar();
        altars.pay(altar, player);
        Mob mob = mobs(altar).get(0);
        killedBy(mob);
        assertTrue(actions.isEmpty(), "an altar mob pays nothing");

        Mob plain = world.spawn(new Location(world, 40, 5, 40), org.bukkit.entity.Zombie.class);
        killedBy(plain);
        assertEquals(1, actions.size(), "the same kill of a normal mob pays");
    }

    private void killedBy(Mob mob) {
        mob.setKiller(player);
        mob.setLastDamageCause(new EntityDamageByEntityEvent(
                player,
                mob,
                EntityDamageEvent.DamageCause.ENTITY_ATTACK,
                DamageSource.builder(DamageType.PLAYER_ATTACK).build(),
                10));
        server.getPluginManager().callEvent(death(mob));
    }

    private static EntityDeathEvent death(Mob mob) {
        return new EntityDeathEvent(
                mob,
                DamageSource.builder(DamageType.GENERIC).build(),
                new ArrayList<>(List.of(new ItemStack(Material.ROTTEN_FLESH))),
                5);
    }

    @Test
    void nothingIsSavedOrLeftAfterAStop() {
        CursedAltar altar = altar();
        altars.pay(altar, player);
        List<Entity> all = new ArrayList<>(altar.model);
        all.addAll(mobs(altar));
        assertTrue(all.stream().noneMatch(Entity::isPersistent), "a crash leaves nothing");
        altars.removeAll();
        assertTrue(all.stream().noneMatch(Entity::isValid));
        assertEquals(Material.AIR, world.getBlockAt(2, 5, 2).getType(), "no block changes");
    }

    @Test
    void aChunkUnloadLeavesNothing() {
        CursedAltar altar = altar();
        List<Entity> idle = List.copyOf(altar.model);
        altars.unload(altar.spot.getChunk());
        assertTrue(idle.stream().noneMatch(Entity::isValid), "hidden until its chunk is back");

        altars.tick();
        altars.pay(altar, player);
        List<Mob> wave = mobs(altar);
        altars.unload(altar.spot.getChunk());
        assertTrue(altars.in(world).isEmpty(), "a fight breaks");
        assertTrue(wave.stream().noneMatch(Entity::isValid));
    }
}
