package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.finds.FindChance;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.text.Rarity;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

class ProspectorRuneTest {

    private Rune rune;

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        MockBukkit.getMock().getScheduler().performOneTick();
        rune = plugin.context().get(RuneRegistry.class).get(ProspectorRuneModule.ID);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void isAnUncommonShovelRune() {
        assertEquals(Rarity.UNCOMMON, rune.item().rarity());
        assertEquals(Set.of(Fit.SHOVEL), rune.fits());
    }

    @Test
    void findChanceRisesFifteenPercentPerRank() {
        for (int rank = 1; rank <= 3; rank++) {
            var source = new Stacking.Source(rune.effect(), rank);
            assertEquals(15.0 * rank, Stacking.total(FindChance.ID, List.of(source)), 1e-9);
        }
    }

    @Test
    void stacksWithTheShovelTrait() {
        var trait = new Stacking.Source(FindChance.ID, 50);
        var rank3 = new Stacking.Source(rune.effect(), 3);
        double total = Stacking.total(FindChance.ID, List.of(trait, rank3));
        assertEquals(95, total, 1e-9);
        assertTrue(FindChance.multiplier(total) > FindChance.multiplier(50));
    }
}
