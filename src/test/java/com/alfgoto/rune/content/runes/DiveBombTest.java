package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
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
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.AllayMock;
import org.mockbukkit.mockbukkit.entity.CowMock;
import org.mockbukkit.mockbukkit.entity.LivingEntityMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.entity.ZombieMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Dive Bomb (docs/jobs/agility.md): damage, radius, the speed needed, no damage to the player, every mob but no player. */
class DiveBombTest {

    private static final DiveBombRules RULES = new DiveBombRules(10, 5, 1.4, 3, 1, 8);

    private ServerMock server;
    private RunePlugin plugin;
    private WorldMock world;
    private Glider player;
    private DiveBombListener dive;
    private double damage = 10;
    private final List<EffectUsedEvent> looks = new ArrayList<>();

    /** A player who is not in water or lava. */
    private static final class Glider extends PlayerMock {
        Glider(ServerMock server, String name) {
            super(server, name);
        }

        @Override
        public void damage(double amount, DamageSource source) {
            setHealth(Math.max(0, getHealth() - amount));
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
        world = server.addSimpleWorld("dive");
        player = new Glider(server, "glider");
        server.addPlayer(player);
        dive = new DiveBombListener(p -> damage, RULES);
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void onLook(EffectUsedEvent event) {
                looks.add(event);
            }
        }, plugin);
        for (int x = -10; x <= 10; x++) {
            for (int z = -10; z <= 10; z++) {
                world.getBlockAt(x, 63, z).setType(Material.STONE);
            }
        }
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    /** The floor of the test is the block at Y 63: standing on it = Y 64. */
    private Location above(double blocks) {
        return new Location(world, 0.5, 64 + blocks, 0.5);
    }

    /** One gliding move straight down, from {@code from} blocks above the floor to {@code to}. */
    private void glide(double from, double to) {
        player.setGliding(true);
        player.setLocation(above(to));
        dive.onMove(new PlayerMoveEvent(player, above(from), above(to)));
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

    private LivingEntity allay(double east) {
        return place(
                new AllayMock(server, UUID.randomUUID()) {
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

    @SuppressWarnings("UnstableApiUsage")
    private boolean cancelled(DamageCause cause) {
        EntityDamageEvent event =
                new EntityDamageEvent(player, cause, DamageSource.builder(DamageType.FALL).build(), 8);
        dive.onDamage(event);
        return event.isCancelled();
    }

    @Test
    void theRuneIsEpicOnHelmetsWithNoMaxRank() {
        Rune rune = plugin.context().get(RuneRegistry.class).get("dive_bomb");
        assertEquals(Rarity.EPIC, rune.rarity());
        assertEquals(Set.of(Fit.HELMET), rune.fits());
        assertTrue(rune.maxRank().isEmpty());
        double[] damages = {10, 15, 20, 25};
        for (int rank = 1; rank <= damages.length; rank++) {
            assertEquals(damages[rank - 1], rune.effect().values().at(rank), 1e-9, "Rank " + rank);
        }
    }

    @Test
    void radiusGrowsWithTheRankAndStopsAt8() {
        double[] radii = {3, 4, 5, 6, 7, 8, 8, 8};
        for (int rank = 1; rank <= radii.length; rank++) {
            assertEquals(radii[rank - 1], RULES.radius(10 + 5 * (rank - 1)), 1e-9, "Rank " + rank);
        }
    }

    @Test
    void aFastLandingHurtsEveryMobButNoPlayerAndBreaksNothing() {
        LivingEntity zombie = zombie(2);
        LivingEntity far = zombie(6);
        LivingEntity cow = cow(1);
        LivingEntity allay = allay(1.5);
        PlayerMock friend = new Glider(server, "friend");
        server.addPlayer(friend);
        friend.setLocation(above(0).add(1, 0, 0));

        glide(4, 2);
        glide(2, 0);

        assertEquals(zombie.getMaxHealth() - 10, zombie.getHealth(), 1e-9);
        assertEquals(far.getMaxHealth(), far.getHealth(), 1e-9);
        assertEquals(Math.max(0, cow.getMaxHealth() - 10), cow.getHealth(), 1e-9);
        assertEquals(allay.getMaxHealth(), allay.getHealth(), 1e-9);
        assertEquals(friend.getMaxHealth(), friend.getHealth(), 1e-9);
        assertEquals(player.getMaxHealth(), player.getHealth(), 1e-9);
        assertEquals(Material.STONE, world.getBlockAt(0, 63, 0).getType());
        assertEquals(1, looks.size());
        assertEquals("dive_bomb", looks.getFirst().effectId());
        assertEquals(3, looks.getFirst().radius(), 1e-9);
    }

    @Test
    void theLastMoveCutShortByTheGroundStillCounts() {
        glide(2.3, 0.3);
        glide(0.3, 0);
        assertEquals(1, looks.size());
    }

    @Test
    void aSlowLandingDoesNothing() {
        LivingEntity zombie = zombie(2);
        glide(2, 1);
        glide(1, 0);
        assertFalse(cancelled(DamageCause.FALL), "a normal landing still hurts");
        assertFalse(cancelled(DamageCause.FLY_INTO_WALL));
        assertEquals(zombie.getMaxHealth(), zombie.getHealth(), 1e-9);
        assertTrue(looks.isEmpty());
    }

    @Test
    void withoutTheRuneNothingHappens() {
        damage = 0;
        glide(2, 0);
        assertFalse(cancelled(DamageCause.FALL));
        assertTrue(looks.isEmpty());
    }

    @Test
    void theLandingGivesNoFallOrCrashDamageAndExplodesOnce() {
        glide(2, 0);
        assertTrue(cancelled(DamageCause.FALL));
        assertTrue(cancelled(DamageCause.FLY_INTO_WALL));
        glide(0, 0.01);
        assertEquals(1, looks.size());
        for (int i = 0; i < DiveBombListener.SHIELD_TICKS; i++) {
            dive.tick(player);
        }
        assertFalse(cancelled(DamageCause.FALL), "a later fall hurts again");
    }

    @Test
    void slidingOnTheGroundIsNotANewLanding() {
        glide(2, 0);
        for (int i = 0; i < DiveBombListener.SHIELD_TICKS; i++) {
            dive.tick(player);
        }
        for (int x = 0; x < 6; x += 2) {
            player.setLocation(above(0).add(x + 2, 0, 0));
            dive.onMove(new PlayerMoveEvent(player, above(0).add(x, 0, 0), above(0).add(x + 2, 0, 0)));
        }
        dive.onGlide(new EntityToggleGlideEvent(player, false));
        assertEquals(1, looks.size());
    }

    @Test
    void theFallDamageAloneIsALanding() {
        glide(6, 4);
        player.setLocation(above(0));
        assertTrue(cancelled(DamageCause.FALL));
        assertEquals(1, looks.size());
    }

    @Test
    void closingTheWingsOnTheGroundIsALanding() {
        glide(6, 4);
        player.setLocation(above(0));
        dive.onGlide(new EntityToggleGlideEvent(player, false));
        assertEquals(1, looks.size());
    }

    @Test
    void aWallInTheAirStillHurts() {
        glide(12, 10);
        assertFalse(cancelled(DamageCause.FLY_INTO_WALL));
        assertTrue(looks.isEmpty());
    }

    @Test
    void aWallInTheAirRightAfterALandingStillHurts() {
        glide(2, 0);
        player.setLocation(above(5));
        assertFalse(cancelled(DamageCause.FLY_INTO_WALL));
    }

    @Test
    void anOldGlideIsForgotten() {
        glide(6, 4);
        for (int i = 0; i <= DiveBombListener.STALE_TICKS; i++) {
            dive.tick(player);
        }
        player.setLocation(above(0));
        assertFalse(cancelled(DamageCause.FALL));
        assertTrue(looks.isEmpty());
    }
}
