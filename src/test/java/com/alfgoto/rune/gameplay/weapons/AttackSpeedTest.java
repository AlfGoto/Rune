package com.alfgoto.rune.gameplay.weapons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

/** The Attack Speed model and Rune (docs/jobs/combat-archery.md, Q5 / Q26 / Q27). */
class AttackSpeedTest {

    private RunePlugin plugin;

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void aPercentMultipliesTheBase() {
        assertEquals(1.4, AttackSpeed.multiplier(40), 1e-9);
        assertEquals(1.4, AttackSpeed.perSecond(1.0, 40), 1e-9);
        assertEquals(2.24, AttackSpeed.perSecond(1.6, 40), 1e-9);
        assertEquals(0.0, AttackSpeed.multiplier(-200));
    }

    @Test
    void aBowDrawGainsExtraTicksInProportion() {
        // x1.5: one extra tick every 2 ticks, so 20 ticks of drawing give 10 extra ticks.
        double owed = 0;
        double gained = 0;
        for (int tick = 0; tick < 20; tick++) {
            double[] extra = AttackSpeed.extraTicks(owed, 1.5);
            gained += extra[0];
            owed = extra[1];
        }
        assertEquals(10, gained, 1e-9);
        assertEquals(0, AttackSpeed.extraTicks(0, 1.0)[0]);
    }

    @Test
    void aSlownessGivesBackAWholeTickEveryFewTicks() {
        double owed = 0;
        int givenBack = 0;
        for (int tick = 0; tick < 20; tick++) {
            double[] extra = AttackSpeed.extraTicks(owed, AttackSpeed.multiplier(-15));
            givenBack += (int) extra[0];
            owed = extra[1];
        }
        // 20 ticks x 0.15 = 3 (the last one may still be owed because of rounding).
        assertEquals(3, givenBack + owed, 1e-9);
    }

    @Test
    void theRuneIsCommonAndAddsTenPercentPerRankWithNoMax() {
        Rune rune = plugin.context().get(RuneRegistry.class).get("attack_speed");
        assertEquals(Rarity.COMMON, rune.item().rarity());
        assertEquals(10, rune.effect().valueAt(1));
        assertEquals(50, rune.effect().valueAt(5));
        assertEquals(100, rune.effect().valueAt(10));
    }

    @Test
    void theRuneFitsEveryWeaponAndNoPickaxe() {
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        ToolLoadout loadout = plugin.context().get(ToolLoadout.class);
        Rune rune = plugin.context().get(RuneRegistry.class).get("attack_speed");
        for (String id : new String[] {"test_sword", "test_dagger", "test_bow", "test_crossbow"}) {
            ItemStack tool = items.create(items.get(id), 1);
            assertTrue(loadout.fits(tool, rune), id);
        }
        assertFalse(loadout.fits(items.create(items.get("test_pickaxe"), 1), rune));
    }
}
