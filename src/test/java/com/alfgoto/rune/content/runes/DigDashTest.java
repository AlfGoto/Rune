package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.content.jobs.CoreJobs;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.text.Rarity;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

/** Dig Dash: Rare, Active, shovel only, range 8 / 12 / 16, cooldown 20 s. */
class DigDashTest {

    private RuneRegistry runes;

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
        runes = MockBukkit.load(RunePlugin.class).context().get(RuneRegistry.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void digDashIsAnActiveRareShovelRuneWithTheDocumentedRangeAndCooldown() {
        var dash = runes.get("dig_dash");
        assertEquals(Rarity.RARE, dash.item().rarity());
        assertEquals(Set.of(Fit.SHOVEL), dash.fits());
        assertTrue(dash.isActive());
        assertEquals(CoreJobs.EXCAVATION, dash.job().orElseThrow());
        assertEquals(8, dash.effect().valueAt(1));
        assertEquals(12, dash.effect().valueAt(2));
        assertEquals(16, dash.effect().valueAt(3));
        assertEquals(20, dash.cooldownSeconds(1));
        assertEquals(20, dash.cooldownSeconds(3));
    }
}
