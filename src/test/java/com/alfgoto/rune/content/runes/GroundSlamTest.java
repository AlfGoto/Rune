package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.runes.Activations;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.CowMock;
import org.mockbukkit.mockbukkit.entity.LivingEntityMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.entity.ZombieMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Ground Slam (docs/jobs/agility.md): damage, radius, the 4-block rule, no fall damage, hostile mobs only. */
class GroundSlamTest {

    private static final GroundSlamRules RULES = new GroundSlamRules(1, 0.5, 4, 3, 1, 8);

    private ServerMock server;
    private RunePlugin plugin;
    private WorldMock world;
    private Faller player;
    private GroundSlamListener slam;
    private double damagePerBlock = 1;
    private boolean onWall;
    private final List<EffectUsedEvent> looks = new ArrayList<>();

    /** A player whose ground, water and flight states the test sets. */
    private static final class Faller extends PlayerMock {
        boolean onGround;

        Faller(ServerMock server) {
            super(server, "faller");
        }

        @Override
        public boolean isOnGround() {
            return onGround;
        }

        @Override
        public boolean isClimbing() {
            return false;
        }

        @Override
        public boolean isInWater() {
            return false;
        }

        @Override
        public boolean isInLava() {
            return false;
        }
    }

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        // MockBukkit SKIPS a test on what it lacks: it has no getVirtualHost for the pack join listener.
        PlayerJoinEvent.getHandlerList().unregister(plugin);
        world = server.addSimpleWorld("slam");
        player = new Faller(server);
        server.addPlayer(player);
        slam = new GroundSlamListener(p -> damagePerBlock, RULES, 2.5, p -> onWall, new Activations(new CooldownService(p -> 0)));
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void onLook(EffectUsedEvent event) {
                looks.add(event);
            }
        }, plugin);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    /** The floor of the test is the block at Y 63: standing on it = Y 64. */
    private Location above(double blocks) {
        return new Location(world, 0.5, 64 + blocks, 0.5);
    }

    private void floor() {
        for (int x = -10; x <= 10; x++) {
            for (int z = -10; z <= 10; z++) {
                world.getBlockAt(x, 63, z).setType(Material.STONE);
            }
        }
    }

    private void sneakAt(double blocks) {
        floor();
        player.setLocation(above(blocks));
        slam.onSneak(new PlayerToggleSneakEvent(player, true));
    }

    private void landOnTheFloor() {
        player.setLocation(above(0));
        player.onGround = true;
        slam.tick(player);
    }

    /** MockBukkit has no damage with a source (it would SKIP the test): these mobs just lose the health. */
    private LivingEntity zombie(double east) {
        return place(
                new ZombieMock(server, UUID.randomUUID()) {
                    @Override
                    public void damage(double amount, DamageSource source) {
                        setHealth(Math.max(0, getHealth() - amount));
                    }
                },
                east);
    }

    private LivingEntity cow(double east) {
        return place(
                new CowMock(server, UUID.randomUUID()) {
                    @Override
                    public void damage(double amount, DamageSource source) {
                        setHealth(Math.max(0, getHealth() - amount));
                    }
                },
                east);
    }

    private LivingEntity place(LivingEntityMock mob, double east) {
        mob.setLocation(above(0).add(east, 0, 0));
        server.registerEntity(mob);
        return mob;
    }

    @Test
    void theRuneIsRareOnBootsWithNoMaxRank() {
        Rune rune = plugin.context().get(RuneRegistry.class).get("ground_slam");
        assertEquals(Rarity.RARE, rune.rarity());
        assertEquals(Set.of(Fit.BOOTS), rune.fits());
        assertTrue(rune.maxRank().isEmpty());
        assertEquals(1, rune.effect().values().at(1), 1e-9);
        assertEquals(3, rune.effect().values().at(5), 1e-9);
    }

    @Test
    void damageGrowsWithEveryFullBlockFallen() {
        assertEquals(10, GroundSlamRules.damage(1, 74, 64), 1e-9);
        assertEquals(15, GroundSlamRules.damage(1.5, 74, 64), 1e-9);
        assertEquals(600, GroundSlamRules.damage(2, 364, 64), 1e-9);
        assertEquals(4, GroundSlamRules.damage(1, 68.9, 64), 1e-9);
        assertEquals(0, GroundSlamRules.damage(1, 64, 70), 1e-9);
    }

    @Test
    void radiusGrowsWithTheRankAndStopsAt8() {
        double[] radii = {3, 4, 5, 6, 7, 8, 8, 8};
        for (int rank = 1; rank <= radii.length; rank++) {
            assertEquals(radii[rank - 1], RULES.radius(1 + 0.5 * (rank - 1)), 1e-9, "Rank " + rank);
        }
    }

    @Test
    void below4BlocksNothingHappens() {
        sneakAt(3.9);
        assertFalse(slam.slamming(player));
        assertTrue(looks.isEmpty());
    }

    @Test
    void sneakingOnAWallStaysThereAndDoesNotSlam() {
        onWall = true;
        sneakAt(10);
        assertFalse(slam.slamming(player));
        assertTrue(looks.isEmpty());
    }

    @Test
    void from4BlocksThePlayerCrashesStraightDown() {
        sneakAt(4);
        assertTrue(slam.slamming(player));
        assertEquals(-2.5, player.getVelocity().getY(), 1e-9);
        assertEquals(0, player.getVelocity().getX(), 1e-9);
    }

    @Test
    void withoutTheRuneNothingHappens() {
        damagePerBlock = 0;
        sneakAt(10);
        assertFalse(slam.slamming(player));
    }

    @Test
    void notWhileGliding() {
        player.setGliding(true);
        sneakAt(10);
        assertFalse(slam.slamming(player));
    }

    @Test
    void theImpactHurtsHostileMobsInTheRadiusOnly() {
        LivingEntity zombie = zombie(2);
        LivingEntity far = zombie(6);
        LivingEntity cow = cow(1);
        PlayerMock friend = server.addPlayer();
        friend.setLocation(above(0).add(1, 0, 0));
        sneakAt(10);

        landOnTheFloor();

        assertEquals(zombie.getMaxHealth() - 10, zombie.getHealth(), 1e-9);
        assertEquals(far.getMaxHealth(), far.getHealth(), 1e-9);
        assertEquals(cow.getMaxHealth(), cow.getHealth(), 1e-9);
        assertEquals(friend.getMaxHealth(), friend.getHealth(), 1e-9);
        assertEquals(player.getMaxHealth(), player.getHealth(), 1e-9);
        EffectUsedEvent impact = looks.getLast();
        assertEquals("ground_slam", impact.effectId());
        assertEquals(3, impact.radius(), 1e-9);
        assertEquals(74, impact.path().getFirst().getY(), 1e-9);
        assertFalse(slam.slamming(player));
    }

    @Test
    void theSlamGivesNoFallDamage() {
        sneakAt(10);
        assertTrue(fall().isCancelled());
        landOnTheFloor();
        assertFalse(fall().isCancelled(), "a later fall hurts again");
    }

    @Test
    void aTeleportEndsTheSlam() {
        sneakAt(10);
        slam.onTeleport(new PlayerTeleportEvent(player, above(10), above(0)));
        assertFalse(slam.slamming(player));
    }

    @Test
    void aSlamThatStopsGoingDownIsGivenUp() {
        sneakAt(10);
        for (int i = 0; i <= GroundSlamListener.STALL_TICKS; i++) {
            slam.tick(player);
        }
        assertFalse(slam.slamming(player));
    }

    @SuppressWarnings("UnstableApiUsage")
    private EntityDamageEvent fall() {
        EntityDamageEvent event = new EntityDamageEvent(
                player, EntityDamageEvent.DamageCause.FALL, DamageSource.builder(DamageType.FALL).build(), 8);
        slam.onFall(event);
        return event;
    }
}
