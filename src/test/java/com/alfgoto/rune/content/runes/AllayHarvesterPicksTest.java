package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class AllayHarvesterPicksTest {

    @Test
    void takesTheNearestOne() {
        assertEquals(Optional.of(1), AllayHarvesterPicks.nearest(List.of(9, 4, 16, 1), d -> d));
    }

    @Test
    void rankNHarvestsOneCropEverySixMinusNSeconds() {
        for (int rank = 1; rank <= 5; rank++) {
            assertEquals(6 - rank, AllayHarvesterPicks.intervalSeconds(rank, 5, 1, 1), 1e-9);
        }
    }

    @Test
    void intervalNeverGoesBelowTheMinimum() {
        assertEquals(1, AllayHarvesterPicks.intervalSeconds(9, 5, 1, 1), 1e-9);
    }

    @Test
    void onlyMatureCropsAreTaken() {
        assertTrue(AllayHarvesterPicks.harvestable(Material.WHEAT, 7, 7));
        assertFalse(AllayHarvesterPicks.harvestable(Material.WHEAT, 6, 7));
        assertFalse(AllayHarvesterPicks.harvestable(Material.WHEAT, 0, 7));
    }

    @Test
    void berryBushesAndOtherBlocksAreNeverTaken() {
        assertFalse(AllayHarvesterPicks.harvestable(Material.SWEET_BERRY_BUSH, 3, 3));
        assertFalse(AllayHarvesterPicks.harvestable(Material.STONE, 7, 7));
    }
}
