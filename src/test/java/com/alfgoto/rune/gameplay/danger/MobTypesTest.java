package com.alfgoto.rune.gameplay.danger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.gameplay.danger.DangerLevel.Dimension;
import java.io.InputStreamReader;
import java.util.List;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class MobTypesTest {

    private static final MobTypes.Settings S = new MobTypes.Settings(
            0.5,
            List.of(
                    new MobTypes.Entry("pillager", Dimension.OVERWORLD, 26, 3),
                    new MobTypes.Entry("ravager", Dimension.OVERWORLD, 50, 1),
                    new MobTypes.Entry("piglin_brute", Dimension.NETHER, 60, 1)));

    @Test
    void nothingBelowTheFirstThreshold() {
        assertNull(MobTypes.pick(S, Dimension.OVERWORLD, 25.9, 0, 0));
    }

    @Test
    void swapRollAboveChanceKeepsVanilla() {
        assertNull(MobTypes.pick(S, Dimension.OVERWORLD, 60, 0.5, 0));
    }

    @Test
    void pickIsWeightedAndOnlyUnlocked() {
        assertEquals("pillager", MobTypes.pick(S, Dimension.OVERWORLD, 30, 0, 0.99));
        assertEquals("pillager", MobTypes.pick(S, Dimension.OVERWORLD, 60, 0, 0.5));
        assertEquals("ravager", MobTypes.pick(S, Dimension.OVERWORLD, 60, 0, 0.9));
    }

    @Test
    void dimensionsAreSeparate() {
        assertNull(MobTypes.pick(S, Dimension.END, 100, 0, 0));
        assertEquals("piglin_brute", MobTypes.pick(S, Dimension.NETHER, 60, 0, 0));
    }

    /** A swap is one mob out and one in: pick only returns a type, never a count. */
    @Test
    void shippedThresholdsStayAboveTheBase() {
        try (var in = getClass().getResourceAsStream("/config.yml")) {
            YamlConfiguration config = YamlConfiguration.loadConfiguration(new InputStreamReader(in));
            var rows = config.getMapList("danger.mob-types.entries");
            assertFalse(rows.isEmpty());
            for (var row : rows) {
                // The Overworld spawn is 5 higher at night: the floor is base + night bonus.
                double floor = config.getDouble("danger.base." + row.get("dimension"))
                        + ("overworld".equals(row.get("dimension")) ? config.getDouble("danger.night-bonus") : 0);
                assertTrue(((Number) row.get("min-level")).doubleValue() > floor, String.valueOf(row.get("type")));
            }
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }
}
