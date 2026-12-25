package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.gameplay.curses.ColossusCurse;
import com.alfgoto.rune.gameplay.playerrunes.AttributeRunes;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.PlayerLoadout;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.weapons.PlayerDamage;
import com.alfgoto.rune.gameplay.weapons.ShotWeapon;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponCopy;
import com.alfgoto.rune.gameplay.jobs.LevelCurve;
import com.alfgoto.rune.storage.PlayerStorage;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.mockbukkit.mockbukkit.entity.ZombieMock;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** The Colossus curse (docs/cursed-runes.md, "Colossus"). */
class ColossusRuneTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private PlayerLoadout loadout;
    private RuneRegistry runes;
    private ActiveEffects effects;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        // MockBukkit SKIPS a test on what it lacks: the player joins before the plugin loads, in a world that has
        // populators (Custom ores).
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
        plugin.context()
                .get(PlayerStorage.class)
                .set(player.getUniqueId(), "account/xp", Double.toString(new LevelCurve(200, 1.3).totalXpForLevel(100)));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private void install(String id, int rank) {
        loadout.install(player.getUniqueId(), runes.get(id), rank);
        effects.refresh(player);
        server.getScheduler().performTicks(4);
    }

    private double attr(Attribute attribute) {
        return player.getAttribute(attribute).getValue();
    }

    private double size() {
        // MockBukkit has no SCALE attribute: read the modifier the Growth / Shrink code computed.
        return 1 + plugin.context().get(AttributeRunes.class).scaleModifier(player);
    }

    @Test
    void heartsSizeAndSpeedByRank() {
        // A Cursed Rune is locked once installed: the numbers by Rank are read on the curse itself.
        var numbers = new ColossusCurse.Numbers(5, 5, 25, 25, 15, 15);
        var curse = new ColossusCurse(new AttributeLayers(plugin));
        double base = attr(Attribute.MOVEMENT_SPEED);
        for (int rank = 1; rank <= 3; rank++) {
            curse.apply(player, numbers, rank);
            assertEquals(20 + 10 * rank, attr(Attribute.MAX_HEALTH), 1e-9);
            assertEquals(25 * rank, numbers.sizeAt(rank), 1e-9);
            assertEquals(base * (1 - 0.15 * rank), attr(Attribute.MOVEMENT_SPEED), 1e-9);
        }
        curse.apply(player, numbers, 0);
        assertEquals(20, attr(Attribute.MAX_HEALTH), 1e-9);
        assertEquals(base, attr(Attribute.MOVEMENT_SPEED), 1e-9);
    }

    @Test
    void theInstalledRuneUsesTheConfigNumbers() {
        double base = attr(Attribute.MOVEMENT_SPEED);
        install("colossus", 1);
        assertEquals(30, attr(Attribute.MAX_HEALTH), 1e-9);
        assertEquals(1.25, size(), 1e-9);
        assertEquals(base * 0.85, attr(Attribute.MOVEMENT_SPEED), 1e-9);
    }

    @Test
    void sizeComposesWithGrowthAndShrink() {
        install("colossus", 2); // +50%
        install("growth", 3); // +30%
        assertEquals(1.8, size(), 1e-9);
        install("shrink", 5); // -50%
        assertEquals(1.3, size(), 1e-9);
    }

    @Test
    void sizeIsPartOfTheSumSoTheLimitsHold() {
        install("shrink", 9); // -90%
        install("colossus", 3); // +75%: the sum is -15%
        assertEquals(0.85, size(), 1e-9);
        // Another size source cannot go over the limits of Growth either (x16).
        plugin.context().get(AttributeRunes.class).addScaleBonus(p -> 100);
        assertEquals(16, size(), 1e-9);
    }

    @Test
    void speedCutIsAppliedLastAndMultiplies() {
        AttributeLayers layers = new AttributeLayers(plugin);
        double base = attr(Attribute.MOVEMENT_SPEED);
        install("colossus", 2); // -30%
        // +100% from another source cannot erase the price: x2 x 0.7.
        layers.set(player, Attribute.MOVEMENT_SPEED, "bonus", 1, AttributeModifier.Operation.MULTIPLY_SCALAR_1);
        server.getScheduler().performTicks(4);
        assertEquals(base * 2 * 0.7, attr(Attribute.MOVEMENT_SPEED), 1e-9);
        // Another curse multiplies too.
        layers.cut(player, Attribute.MOVEMENT_SPEED, "other_curse", 50, 0);
        assertEquals(base * 2 * 0.7 * 0.5, attr(Attribute.MOVEMENT_SPEED), 1e-9);
    }

    @Test
    void heartsAddToVitality() {
        install("colossus", 3);
        install("vitality", 1); // +1 heart
        assertEquals(20 + 30 + 2, attr(Attribute.MAX_HEALTH), 1e-9);
    }
}
