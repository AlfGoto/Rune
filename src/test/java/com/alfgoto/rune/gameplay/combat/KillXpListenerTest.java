package com.alfgoto.rune.gameplay.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.jobs.LevelCurve;
import com.alfgoto.rune.storage.PlayerStorage;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class KillXpListenerTest {

    private static final KillXpSettings SETTINGS = new KillXpSettings(
            new EnumMap<>(Map.of(EntityType.ZOMBIE, 4.0, EntityType.SKELETON, 4.0)),
            0.05, 0.25, 8, 60, 2, 0.25, 0.25, 3);

    private final Job combat = Job.builder("combat").build();
    private final Job archery = Job.builder("archery").build();

    private ServerMock server;
    private World world;
    private PlayerMock player;
    private JobProgress progress;
    private double danger;
    private final List<JobActionEvent> actions = new ArrayList<>();

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("w");
        player = server.addPlayer();
        progress = new JobProgress(new MemoryStorage(), new LevelCurve(50, 1.3), new LevelCurve(200, 1.3));
        JobRegistry jobs = new JobRegistry();
        jobs.register(combat);
        jobs.register(archery);
        Plugin plugin = MockBukkit.createMockPlugin();
        danger = 0;
        server.getPluginManager()
                .registerEvents(
                        new KillXpListener(
                                plugin,
                                SETTINGS,
                                location -> danger,
                                stack -> stack.getType() == Material.WOODEN_SWORD,
                                jobs,
                                progress),
                        plugin);
        server.getPluginManager().registerEvents(new Recorder(), plugin);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private final class Recorder implements Listener {
        @EventHandler
        public void onAction(JobActionEvent event) {
            actions.add(event);
        }
    }

    private Zombie zombie(double x) {
        return (Zombie) world.spawnEntity(new Location(world, x, 64, 0), EntityType.ZOMBIE);
    }

    private void killWithSword(Zombie mob) {
        player.getInventory().setItemInMainHand(new ItemStack(Material.WOODEN_SWORD));
        kill(mob, player);
    }

    private void kill(Zombie mob, org.bukkit.entity.Entity damager) {
        mob.setLastDamageCause(new EntityDamageByEntityEvent(
                damager, mob, EntityDamageEvent.DamageCause.ENTITY_ATTACK, 5.0));
        mob.setKiller(player);
        server.getPluginManager().callEvent(new EntityDeathEvent(mob, org.bukkit.damage.DamageSource.builder(
                org.bukkit.damage.DamageType.PLAYER_ATTACK).build(), new ArrayList<>()));
    }

    @Test
    void aBeamKillByAWeaponCopyCountsTheCopysWeaponForArchery() {
        ItemStack wand = new ItemStack(Material.BLAZE_ROD);
        var listener = new KillXpListener(
                MockBukkit.createMockPlugin(), SETTINGS, location -> danger, stack -> false, jobs(), progress,
                () -> wand, () -> null);
        Zombie mob = zombie(0);
        var arrowType = org.bukkit.damage.DamageSource.builder(org.bukkit.damage.DamageType.ARROW)
                .withCausingEntity(player)
                .withDirectEntity(player)
                .build();
        mob.setLastDamageCause(new EntityDamageByEntityEvent(
                player, mob, EntityDamageEvent.DamageCause.PROJECTILE, arrowType, 5.0));
        mob.setKiller(player);
        // The hand is empty: the Allay shot with a weapon in the hotbar.
        listener.onDeath(new EntityDeathEvent(mob, arrowType, new ArrayList<>()));

        assertEquals(4, progress.jobXp(player.getUniqueId(), archery), 1e-9);
        assertEquals(wand, actions.get(0).tool());
    }

    /** A Zap, Allay Guardian, Ground Slam or Thorns kill: dealt by the player, with no weapon. */
    private void killWithRune(org.bukkit.damage.DamageType type, Material held) {
        var listener = new KillXpListener(
                MockBukkit.createMockPlugin(), SETTINGS, location -> danger,
                stack -> stack.getType() == Material.WOODEN_SWORD, jobs(), progress,
                () -> null, () -> null, shot -> null, mob -> null, stack -> stack.getType() == Material.BOW);
        player.getInventory().setItemInMainHand(new ItemStack(held));
        Zombie mob = zombie(0);
        var source = org.bukkit.damage.DamageSource.builder(type)
                .withCausingEntity(player)
                .withDirectEntity(player)
                .build();
        mob.setLastDamageCause(new EntityDamageByEntityEvent(
                player, mob, EntityDamageEvent.DamageCause.CUSTOM, source, 5.0));
        mob.setKiller(player);
        listener.onDeath(new EntityDeathEvent(mob, source, new ArrayList<>()));
    }

    @Test
    void aRuneKillWithABowInHandGivesArcheryXp() {
        killWithRune(org.bukkit.damage.DamageType.LIGHTNING_BOLT, Material.BOW);
        assertEquals(4, progress.jobXp(player.getUniqueId(), archery), 1e-9);
    }

    @Test
    void aRuneKillWithAToolOrAnEmptyHandGivesCombatXp() {
        killWithRune(org.bukkit.damage.DamageType.EXPLOSION, Material.WOODEN_PICKAXE);
        killWithRune(org.bukkit.damage.DamageType.THORNS, Material.AIR);
        assertEquals(8, progress.jobXp(player.getUniqueId(), combat), 1e-9);
        assertEquals(0, progress.jobXp(player.getUniqueId(), archery), 1e-9);
    }

    private JobRegistry jobs() {
        JobRegistry jobs = new JobRegistry();
        jobs.register(combat);
        jobs.register(archery);
        return jobs;
    }

    @Test
    void swordKillGivesCombatXp() {
        killWithSword(zombie(0));
        assertEquals(4, progress.jobXp(player.getUniqueId(), combat), 1e-9);
        assertEquals(0, progress.jobXp(player.getUniqueId(), archery), 1e-9);
        assertEquals(1, actions.size());
        assertEquals(4, actions.get(0).xp(), 1e-9);
        assertTrue(actions.get(0).location() != null);
    }

    @Test
    void arrowKillGivesArcheryXp() {
        Zombie mob = zombie(0);
        Arrow arrow = (Arrow) world.spawnEntity(new Location(world, 5, 64, 0), EntityType.ARROW);
        arrow.setShooter(player);
        kill(mob, arrow);
        assertEquals(4, progress.jobXp(player.getUniqueId(), archery), 1e-9);
        assertEquals(0, progress.jobXp(player.getUniqueId(), combat), 1e-9);
    }

    /** The lightning of a turret's Storm Bow: arrow-type damage by the player, whose hand is empty. */
    @Test
    void aCopysArrowTypeDamageGivesArcheryXpWithAnEmptyHand() {
        Plugin plugin = MockBukkit.createMockPlugin();
        JobRegistry jobs = new JobRegistry();
        jobs.register(archery);
        KillXpListener listener = new KillXpListener(
                plugin, SETTINGS, location -> 0, stack -> false, jobs, progress,
                () -> new ItemStack(Material.BOW), () -> null);
        Zombie mob = zombie(0);
        mob.setLastDamageCause(new EntityDamageByEntityEvent(
                player,
                mob,
                EntityDamageEvent.DamageCause.PROJECTILE,
                org.bukkit.damage.DamageSource.builder(org.bukkit.damage.DamageType.ARROW)
                        .withCausingEntity(player)
                        .withDirectEntity(player)
                        .build(),
                6.0));
        mob.setKiller(player);
        listener.onDeath(new EntityDeathEvent(mob, org.bukkit.damage.DamageSource.builder(
                org.bukkit.damage.DamageType.ARROW).build(), new ArrayList<>()));
        assertEquals(4, progress.jobXp(player.getUniqueId(), archery), 1e-9);
    }

    @Test
    void fistsGiveNothing() {
        kill(zombie(0), player);
        assertEquals(0, progress.jobXp(player.getUniqueId(), combat), 1e-9);
        assertTrue(actions.isEmpty());
    }

    @Test
    void xpGrowsFivePercentPerDangerLevel() {
        danger = 20;
        killWithSword(zombie(0));
        assertEquals(8, progress.jobXp(player.getUniqueId(), combat), 1e-9);
    }

    @Test
    void spawnerMobGivesAQuarter() {
        Zombie mob = (Zombie) world.spawnEntity(
                new Location(world, 0, 64, 0), EntityType.ZOMBIE, CreatureSpawnEvent.SpawnReason.SPAWNER);
        killWithSword(mob);
        assertEquals(1, progress.jobXp(player.getUniqueId(), combat), 1e-9);
        assertEquals(0.25, actions.get(0).killShare(), 1e-9);
    }

    @Test
    void repeatedKillsInOneSpotGiveLess() {
        killWithSword(zombie(0));
        killWithSword(zombie(1));
        double before = progress.jobXp(player.getUniqueId(), combat);
        assertEquals(8, before, 1e-9);
        killWithSword(zombie(2)); // third kill: 2 free kills used
        assertEquals(3, progress.jobXp(player.getUniqueId(), combat) - before, 1e-9); // 4 x 0.75
        assertEquals(1, actions.get(0).killShare(), 1e-9);
        assertEquals(0.75, actions.get(2).killShare(), 1e-9);
    }

    @Test
    void killsFarApartStayFull() {
        killWithSword(zombie(0));
        killWithSword(zombie(100));
        killWithSword(zombie(200));
        assertEquals(12, progress.jobXp(player.getUniqueId(), combat), 1e-9);
    }

    private static final class MemoryStorage implements PlayerStorage {
        private final Map<String, String> data = new HashMap<>();

        @Override
        public Optional<String> get(UUID player, String key) {
            return Optional.ofNullable(data.get(player + key));
        }

        @Override
        public void set(UUID player, String key, String value) {
            data.put(player + key, value);
        }

        @Override
        public void remove(UUID player, String key) {
            data.remove(player + key);
        }
    }
}
