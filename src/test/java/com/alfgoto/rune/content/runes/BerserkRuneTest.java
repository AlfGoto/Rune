package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.curses.BerserkCurse;
import com.alfgoto.rune.gameplay.jobs.LevelCurve;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.PlayerLoadout;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.storage.PlayerStorage;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Zombie;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent.RegainReason;
import org.bukkit.generator.BlockPopulator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** The Berserk curse (docs/cursed-runes.md, "Berserk"). */
class BerserkRuneTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private Zombie zombie;
    private PlayerLoadout loadout;
    private RuneRegistry runes;
    private ActiveEffects effects;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        WorldMock world = new WorldMock() {
            private final List<BlockPopulator> populators = new ArrayList<>();

            @Override
            public List<BlockPopulator> getPopulators() {
                return populators;
            }
        };
        server.addWorld(world);
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        loadout = plugin.context().get(PlayerLoadout.class);
        runes = plugin.context().get(RuneRegistry.class);
        effects = plugin.context().get(ActiveEffects.class);
        zombie = world.spawn(new Location(world, 3, 5, 3), Zombie.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    /** A Cursed Rune is locked, so each Rank is tried on a new player. */
    private void berserk(int rank) {
        player = server.addPlayer();
        plugin.context()
                .get(PlayerStorage.class)
                .set(player.getUniqueId(), "account/xp", Double.toString(new LevelCurve(200, 1.3).totalXpForLevel(100)));
        loadout.install(player.getUniqueId(), runes.get("berserk"), rank);
        effects.refresh(player);
    }

    private double hit() {
        DamageSource source = DamageSource.builder(DamageType.PLAYER_ATTACK)
                .withCausingEntity(player)
                .withDirectEntity(player)
                .build();
        var event = new EntityDamageByEntityEvent(player, zombie, DamageCause.ENTITY_ATTACK, source, 10);
        server.getPluginManager().callEvent(event);
        return event.getDamage();
    }

    private EntityRegainHealthEvent heal(RegainReason reason) {
        var event = new EntityRegainHealthEvent(player, 4, reason);
        server.getPluginManager().callEvent(event);
        return event;
    }

    @Test
    void bonusGrowsEvenlyWithMissingHealthAndRank() {
        berserk(1);
        player.setHealth(20);
        assertEquals(10, hit(), 1e-9);
        player.setHealth(11);
        assertEquals(10 * (1 + 0.5), hit(), 1e-9);
        player.setHealth(2);
        assertEquals(20, hit(), 1e-9);
        berserk(2);
        player.setHealth(2);
        assertEquals(30, hit(), 1e-9);
        berserk(3);
        player.setHealth(2);
        assertEquals(40, hit(), 1e-9);
        player.setHealth(20);
        assertEquals(10, hit(), 1e-9);
    }

    @Test
    void noBonusWithoutTheRune() {
        player.setHealth(2);
        assertEquals(10, hit(), 1e-9);
    }

    @Test
    void missingHealthMath() {
        assertEquals(0, BerserkCurse.missing(20, 20), 1e-9);
        assertEquals(1, BerserkCurse.missing(2, 20), 1e-9);
        assertEquals(1, BerserkCurse.missing(1, 20), 1e-9);
        assertEquals(1, BerserkCurse.missing(2, 2), 1e-9);
        assertEquals(0.5, BerserkCurse.missing(6, 10), 1e-9);
    }

    @Test
    void foodNeverHeals() {
        assertEquals(false, heal(RegainReason.SATIATED).isCancelled());
        berserk(1);
        assertTrue(heal(RegainReason.SATIATED).isCancelled());
        assertTrue(heal(RegainReason.EATING).isCancelled());
    }

    @Test
    void otherHealingIsCutByRank() {
        double[] expected = {4, 3, 2};
        for (int rank = 1; rank <= 3; rank++) {
            berserk(rank);
            var event = heal(RegainReason.MAGIC);
            assertEquals(false, event.isCancelled());
            assertEquals(expected[rank - 1], event.getAmount(), 1e-9);
        }
    }

    @Test
    void healingCutMultiplies() {
        assertEquals(1.5, BerserkCurse.healed(4, 50) * 0.75, 1e-9);
        assertEquals(0, BerserkCurse.healed(4, 100), 1e-9);
    }
}
