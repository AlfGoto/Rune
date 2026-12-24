package com.alfgoto.rune.gameplay.bearers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.gameplay.danger.DangerLevel;
import com.alfgoto.rune.gameplay.danger.DangerSettings;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Mob;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Rune Bearers (docs/rune-bearers.md): who becomes one, and what stays after a reload. */
class RuneBearersTest {

    private ServerMock server;
    private RunePlugin plugin;
    private WorldMock world;
    private RuneBearers bearers;
    private double roll = 0;
    private long tick;
    private final List<Integer> acted = new ArrayList<>();

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        world = server.addSimpleWorld("far");
        world.setSpawnLocation(new Location(world, 0, 64, 0));
        world.setTime(1000);
        // 100 blocks = 1 Danger Level, nothing else: the level is easy to read from x.
        DangerLevel danger = new DangerLevel(new DangerSettings(100, 1, 1, 1, 0, 0, 0, 0, 0), null);
        Random random = new Random() {
            @Override
            public double nextDouble() {
                return roll;
            }
        };
        bearers = new RuneBearers(
                RuneBearersModule.settings(plugin.getConfig()),
                danger,
                plugin.context().get(RuneRegistry.class),
                new AttributeLayers(plugin),
                random);
        bearers.add(new BearerAbility() {
            @Override
            public String runeId() {
                return "zap";
            }

            @Override
            public boolean canCarry(Mob mob) {
                return true;
            }

            @Override
            public EntityType testMob() {
                return EntityType.HUSK;
            }

            @Override
            public int periodTicks() {
                return 40;
            }

            @Override
            public void act(Mob bearer, int rank) {
                acted.add(rank);
            }
        });
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private Mob mobAt(double x) {
        return (Mob) world.spawnEntity(new Location(world, x, 64, 0), EntityType.ZOMBIE);
    }

    private void spawn(Mob mob, SpawnReason reason) {
        new BearerListener(bearers).onSpawn(new CreatureSpawnEvent(mob, reason));
    }

    private void beat() {
        bearers.beat(++tick);
    }

    @Test
    void chanceAndRankFollowTheDangerLevel() {
        BearerSettings settings = RuneBearersModule.settings(plugin.getConfig());
        var overworld = DangerLevel.Dimension.OVERWORLD;
        assertEquals(0, settings.chance(overworld, 29.9));
        assertEquals(0.01, settings.chance(overworld, 30), 1e-9);
        assertEquals(0.02, settings.chance(overworld, 40), 1e-9);
        assertEquals(0.04, settings.chance(overworld, 200), 1e-9);
        assertEquals(0, settings.chance(DangerLevel.Dimension.NETHER, 59));
        assertEquals(1, settings.rank(overworld, 30));
        assertEquals(2, settings.rank(overworld, 45));
        assertEquals(3, settings.rank(overworld, 60));
        assertEquals(3, settings.rank(overworld, 500));
    }

    @Test
    void neverBelowTheMinimumDangerLevel() {
        Mob mob = mobAt(2900);
        spawn(mob, SpawnReason.NATURAL);
        assertFalse(RuneBearers.isBearer(mob));
    }

    @Test
    void aboveTheMinimumTheChanceAndTheRankApply() {
        roll = 0.011; // Above 1%: not at level 30.
        Mob unlucky = mobAt(3000);
        spawn(unlucky, SpawnReason.NATURAL);
        assertFalse(RuneBearers.isBearer(unlucky));

        roll = 0.009;
        Mob lucky = mobAt(4500);
        spawn(lucky, SpawnReason.NATURAL);
        assertEquals("zap", RuneBearers.runeOf(lucky).orElseThrow());
        assertEquals(2, RuneBearers.rankOf(lucky));
        assertTrue(lucky.isGlowing());
    }

    @Test
    void spawnerEggAndCommandMobsAreNeverBearers() {
        for (SpawnReason reason :
                List.of(SpawnReason.SPAWNER, SpawnReason.SPAWNER_EGG, SpawnReason.COMMAND, SpawnReason.CUSTOM)) {
            Mob mob = mobAt(5000);
            spawn(mob, reason);
            assertFalse(RuneBearers.isBearer(mob), reason.name());
        }
    }

    @Test
    void neverTwoWithin64Blocks() {
        Mob first = mobAt(5000);
        spawn(first, SpawnReason.NATURAL);
        Mob near = mobAt(5060);
        spawn(near, SpawnReason.NATURAL);
        Mob far = mobAt(5070);
        spawn(far, SpawnReason.NATURAL);
        assertTrue(RuneBearers.isBearer(first));
        assertFalse(RuneBearers.isBearer(near));
        assertTrue(RuneBearers.isBearer(far));
    }

    @Test
    void stillABearerAfterAChunkReload() {
        Mob mob = mobAt(5000);
        spawn(mob, SpawnReason.NATURAL);
        beat();
        ItemDisplay display = bearers.displayOf(mob).orElseThrow();
        assertFalse(display.isPersistent());
        mob.setHealth(7);

        bearers.unload(mob);
        assertFalse(display.isValid());
        bearers.load(mob);
        beat();

        assertTrue(RuneBearers.isBearer(mob));
        assertEquals(7, mob.getHealth(), 1e-9);
        assertTrue(mob.getAttribute(Attribute.MAX_HEALTH).getValue() > 20);
        assertTrue(bearers.displayOf(mob).orElseThrow().isValid());
    }

    @Test
    void noFloatingRuneIsLeftBehind() {
        Mob dead = mobAt(5000);
        spawn(dead, SpawnReason.NATURAL);
        Mob despawned = mobAt(6000);
        spawn(despawned, SpawnReason.NATURAL);
        Mob stopped = mobAt(7000);
        spawn(stopped, SpawnReason.NATURAL);
        beat();
        ItemDisplay first = bearers.displayOf(dead).orElseThrow();
        ItemDisplay second = bearers.displayOf(despawned).orElseThrow();
        ItemDisplay third = bearers.displayOf(stopped).orElseThrow();

        bearers.forget(dead);
        despawned.remove();
        beat();
        bearers.unloadAll();

        assertFalse(first.isValid());
        assertFalse(second.isValid());
        assertFalse(third.isValid());
    }

    @Test
    void theAbilityActsOnItsPeriodAndOnlyOncePerTick() {
        Mob mob = mobAt(5000);
        spawn(mob, SpawnReason.NATURAL);
        for (int i = 0; i < 41; i++) {
            beat();
            bearers.beat(tick); // A second player calls the same tick.
        }
        assertEquals(List.of(2, 2), acted); // Level 50: Rank II.
    }
}
