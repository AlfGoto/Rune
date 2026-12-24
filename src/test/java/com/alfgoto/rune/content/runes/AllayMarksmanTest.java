package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponCopy;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

/** Allay Marksman: how often and how the Allay shoots with the weapon (docs/jobs/combat-archery.md). */
class AllayMarksmanTest {

    private ItemRegistry items;
    private ToolLoadout loadout;
    private WeaponCopies copies;
    private RuneConfig config;
    private RuneRegistry runes;

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        items = plugin.context().get(ItemRegistry.class);
        loadout = plugin.context().get(ToolLoadout.class);
        copies = plugin.context().get(WeaponCopies.class);
        runes = plugin.context().get(RuneRegistry.class);
        config = plugin.context().config();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    /** The shot of a copy of the weapon {@code id}, with extra effect sources (Runes). */
    private CopyShotPlan shot(String id, Stacking.Source... extra) {
        var item = items.get(id);
        var stack = items.create(item, 1);
        List<Stacking.Source> sources = new ArrayList<>(loadout.sources(stack));
        sources.addAll(List.of(extra));
        WeaponCopy copy = copies.copyOf(stack, sources).orElseThrow();
        return CopyShotPlan.of(config, item, items.toolStats(item).orElseThrow().kind(), copy);
    }

    private static Stacking.Source rune(String effect, double value) {
        return new Stacking.Source(effect, value);
    }

    /** Shots in {@code ticks} ticks when a mob is always there. */
    private static int shots(CopyShotPlan shot, int ticks) {
        var clock = new AllayMarksmanModule.Clock();
        int fired = 0;
        for (int tick = 0; tick < ticks; tick++) {
            if (clock.tick(shot.perSecond())) {
                clock.fired(shot.bolts(), 10);
                fired++;
            }
        }
        return fired;
    }

    @Test
    void theRuneIsAnEpicAllayRuneForBowLikeWeapons() {
        assertTrue(runes.find(AllayMarksmanModule.ID).isPresent());
    }

    @Test
    void aBowShootsArrowsAtItsAttackSpeed() {
        var shot = shot("test_bow");
        assertEquals(false, shot.beam());
        assertEquals(1.0, shot.perSecond(), 1e-9);
        // Ready at once, then one per second: ticks 0, 19, 39, 59, 79 and 99.
        assertEquals(6, shots(shot, 100));
    }

    @Test
    void attackSpeedAndMultishotCarryOver() {
        var shot = shot("test_bow", rune("attack_speed", 100), rune("multishot", 2));
        assertEquals(2.0, shot.perSecond(), 1e-9);
        assertEquals(2, shot.extra());
        assertEquals(11, shots(shot, 100));
    }

    @Test
    void multishotMakesAConeAroundTheShotAtTheMob() {
        Vector aim = new Vector(0, 0, 3);

        List<Vector> volley = AllayMarksmanModule.volley(aim, 6, 2.4);

        assertEquals(7, volley.size());
        assertEquals(new Vector(0, 0, 3), volley.getFirst());
        for (int i = 0; i < 6; i++) {
            assertEquals(7.2 * Math.sqrt((i + 1) / 6.0), Math.toDegrees(aim.angle(volley.get(i + 1))), 1e-2);
        }
        assertTrue(volley.stream().anyMatch(shot -> Math.abs(shot.getY()) > 0.1), "height: " + volley);
    }

    @Test
    void theLaserRuneShootsBeamsAtTheLaserCooldown() {
        var shot = shot("test_bow", rune("laser", 2), rune("attack_speed", 100));
        assertTrue(shot.beam());
        assertEquals("laser", shot.look());
        assertEquals(30, shot.range(), 1e-9);
        assertEquals(2.0, shot.perSecond(), 1e-9);
    }

    @Test
    void aWandShootsItsOwnBeamAndTheLaserRuneDoesNothing() {
        var shot = shot("adept_wand", rune("laser", 4), rune("multishot", 3));
        assertTrue(shot.beam());
        assertEquals("wand_laser_uncommon", shot.look());
        assertEquals(30, shot.range(), 1e-9);
        assertEquals(1.25, shot.perSecond(), 1e-9);
        assertEquals(0, shot.extra());
    }

    @Test
    void aRepeaterShootsItsThreeBoltsThenReloads() {
        var shot = shot("repeater");
        assertEquals(3, shot.bolts());
        var clock = new AllayMarksmanModule.Clock();
        List<Integer> ticks = new ArrayList<>();
        for (int tick = 0; tick < 60; tick++) {
            if (clock.tick(shot.perSecond())) {
                clock.fired(shot.bolts(), 10);
                ticks.add(tick);
            }
        }
        // 3 bolts 10 ticks apart; the reload (0.8 per second = 25 ticks) starts after the last one.
        assertEquals(List.of(0, 10, 20), ticks.subList(0, 3));
        assertTrue(ticks.get(3) >= 40, "reload after the bolts, was " + ticks);
    }

    @Test
    void aReadyShotWaitsForAMobAndLooksAgainEveryFiveTicks() {
        var clock = new AllayMarksmanModule.Clock();
        List<Integer> looks = new ArrayList<>();
        for (int tick = 0; tick < 20; tick++) {
            if (clock.tick(1.0)) {
                looks.add(tick);
                clock.hold();
            }
        }
        assertEquals(List.of(0, 5, 10, 15), looks);
    }

    @Test
    void itAimsAboveAFarTargetToMakeUpForGravity() {
        Vector aim = AllayMarksmanModule.aim(new Vector(0, 0, 0), new Vector(15, 0, 0), 3);
        assertEquals(15, aim.getX(), 1e-9);
        assertEquals(0.625, aim.getY(), 1e-9);
    }
}
