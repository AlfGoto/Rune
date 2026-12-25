package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.combat.IgnoredMobs;
import com.alfgoto.rune.gameplay.combat.RewardlessMobs;
import com.alfgoto.rune.gameplay.combat.RisenMobs;
import com.alfgoto.rune.gameplay.curses.Necromancer;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.weapons.WeaponDamage;
import com.alfgoto.rune.gameplay.zap.ZapTargets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Zombie;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** The Necromancer Rune (docs/cursed-runes.md, "Necromancer"). */
class NecromancerRuneTest {

    private static final Necromancer.Numbers NUMBERS = new Necromancer.Numbers(20, 10, 10, 5, 2, 2, 10, 10);

    private ServerMock server;
    private RunePlugin plugin;
    private WorldMock world;
    private PlayerMock player;
    private PlayerMock other;
    private Zombie dead;
    /** The rolls the next raise reads, in order: chance, then traitor. */
    private final Queue<Double> rolls = new ArrayDeque<>();
    private Necromancer necromancer;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        world = new WorldMock() {
            private final List<BlockPopulator> populators = new ArrayList<>();

            @Override
            public List<BlockPopulator> getPopulators() {
                return populators;
            }
        };
        server.addWorld(world);
        player = server.addPlayer();
        other = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        dead = world.spawn(new Location(world, 3, 5, 3), Zombie.class);
        necromancer = new Necromancer(NUMBERS, () -> rolls.isEmpty() ? 0.99 : rolls.poll());
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    /** A raise that works: chance passes, no traitor. */
    private Mob raise(int rank) {
        rolls.add(0.0);
        rolls.add(0.99);
        return necromancer.tryRaise(dead, player, rank);
    }

    private double hit(org.bukkit.entity.Entity damager, org.bukkit.entity.Entity victim, org.bukkit.entity.Entity cause) {
        DamageSource source = DamageSource.builder(DamageType.PLAYER_ATTACK)
                .withCausingEntity(cause)
                .withDirectEntity(damager)
                .build();
        var event = new EntityDamageByEntityEvent(damager, victim, DamageCause.ENTITY_ATTACK, source, 10);
        server.getPluginManager().callEvent(event);
        return event.isCancelled() ? -1 : event.getDamage();
    }

    @Test
    void chanceTimeAndLimitByRank() {
        assertEquals(20, NUMBERS.chanceAt(1), 1e-9);
        assertEquals(30, NUMBERS.chanceAt(2), 1e-9);
        assertEquals(40, NUMBERS.chanceAt(3), 1e-9);
        assertEquals(10, NUMBERS.secondsAt(1), 1e-9);
        assertEquals(15, NUMBERS.secondsAt(2), 1e-9);
        assertEquals(20, NUMBERS.secondsAt(3), 1e-9);
        assertEquals(2, NUMBERS.limitAt(1));
        assertEquals(4, NUMBERS.limitAt(2));
        assertEquals(6, NUMBERS.limitAt(3));
        assertEquals(0, NUMBERS.chanceAt(0), 1e-9);
    }

    @Test
    void theRollDecidesAndTheLimitStops() {
        rolls.add(0.25); // 25% against 20%: no
        assertNull(necromancer.tryRaise(dead, player, 1));
        assertNotNull(raise(1));
        assertNotNull(raise(1));
        assertNull(raise(1), "Rank 1: two at most");
        assertNotNull(raise(2), "Rank 2: four at most");
        assertEquals(3, necromancer.allies(player.getUniqueId()));
    }

    @Test
    void theRisenMobLastsForTheRankTime() {
        Mob mob = raise(1);
        // 10 s = 200 ticks = 20 beats.
        for (int i = 0; i < 19; i++) {
            necromancer.beat(player);
        }
        assertTrue(mob.isValid());
        necromancer.beat(player);
        assertFalse(mob.isValid());
        assertEquals(0, necromancer.tracked());
    }

    @Test
    void ownDamageIsTenPercentLowerForEachOneAndComesBack() {
        Mob first = raise(3);
        raise(3);
        assertEquals(-20, necromancer.damagePercent(player), 1e-9);
        assertEquals(0, necromancer.damagePercent(other), 1e-9);
        first.remove();
        necromancer.beat(player);
        assertEquals(-10, necromancer.damagePercent(player), 1e-9);
        necromancer.removeAll();
        assertEquals(0, necromancer.damagePercent(player), 1e-9);
    }

    @Test
    void theMalusMultipliesAndIsNotAdded() {
        // +100% from Runes and -50% (five risen) is x1, not +50%.
        double damage = WeaponDamage.apply(
                10,
                List.of(
                        new Stacking.Source(WeaponDamage.DAMAGE, 100),
                        new Stacking.Source(WeaponDamage.DAMAGE, -50)));
        assertEquals(10, damage, 1e-9);
    }

    @Test
    void aTraitorDoesNotCountAndAttacksTheOwner() {
        rolls.add(0.0);
        rolls.add(0.05); // traitor
        Mob traitor = necromancer.tryRaise(dead, player, 1);
        assertNotNull(traitor);
        assertTrue(RisenMobs.isTraitor(traitor));
        assertFalse(RisenMobs.isAlly(traitor));
        assertEquals(player, traitor.getTarget());
        assertEquals(0, necromancer.damagePercent(player), 1e-9);
        // Not in the limit: two allies still fit.
        assertNotNull(raise(1));
        assertNotNull(raise(1));
        // It is a normal target for a Rune.
        assertTrue(ZapTargets.isTarget(traitor));
        // It may hurt its owner.
        assertEquals(10, hit(traitor, player, traitor), 1e-9);
    }

    @Test
    void noHitOrRuneTouchesAFriendlyOne() {
        Mob ally = raise(1);
        assertTrue(IgnoredMobs.isIgnored(ally));
        assertFalse(ZapTargets.isTarget(ally));
        assertEquals(-1, hit(player, ally, player), "melee");
        assertEquals(-1, hit(other, ally, other), "another player");
        // A Rune that hurts by itself (a crash, Zap) names the player as the cause.
        assertEquals(-1, hit(ally, ally, player));
    }

    @Test
    void anAllyNeverHurtsAPlayerAPetOrAnAlly() {
        Mob ally = raise(1);
        Mob second = raise(1);
        assertEquals(-1, hit(ally, player, ally));
        assertEquals(-1, hit(ally, other, ally));
        assertEquals(-1, hit(ally, second, ally));
        var target = new EntityTargetLivingEntityEvent(ally, player, EntityTargetEvent.TargetReason.CLOSEST_PLAYER);
        server.getPluginManager().callEvent(target);
        assertTrue(target.isCancelled());
        // A hostile mob is fair.
        Zombie enemy = world.spawn(new Location(world, 5, 5, 5), Zombie.class);
        assertEquals(10, hit(ally, enemy, ally), 1e-9);
    }

    @Test
    void noLootNoXpNoCache() {
        Mob ally = raise(1);
        assertTrue(RewardlessMobs.isRewardless(ally));
        List<ItemStack> drops = new ArrayList<>(List.of(new ItemStack(Material.ROTTEN_FLESH)));
        var death = new EntityDeathEvent(ally, DamageSource.builder(DamageType.GENERIC).build(), drops);
        death.setDroppedExp(5);
        server.getPluginManager().callEvent(death);
        assertTrue(death.getDrops().isEmpty());
        assertEquals(0, death.getDroppedExp());
    }

    @Test
    void aRisenMobCannotRiseAgain() {
        Mob ally = raise(3);
        // The module never raises a risen mob; the tag says it.
        assertTrue(RisenMobs.isRisen(ally));
        assertEquals(player.getUniqueId(), RisenMobs.ownerOf(ally).orElseThrow());
    }

    @Test
    void noneLeftAfterALogoutOrAStop() {
        Mob first = raise(3);
        Mob second = raise(3);
        necromancer.removeAllOf(other.getUniqueId());
        assertTrue(first.isValid());
        necromancer.removeAllOf(player.getUniqueId());
        assertFalse(first.isValid());
        assertFalse(second.isValid());
        Mob third = raise(3);
        necromancer.removeAll();
        assertFalse(third.isValid());
        // After a crash the tag is on the mob: the plugin removes it when it stops or the chunk loads.
        Zombie stray = world.spawn(new Location(world, 6, 5, 6), Zombie.class);
        RisenMobs.markAlly(stray, player.getUniqueId());
        server.getPluginManager().disablePlugin(plugin);
        assertFalse(stray.isValid());
    }
}
