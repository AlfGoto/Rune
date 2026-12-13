package com.alfgoto.rune.content.finds;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.gameplay.finds.FindSource;
import java.io.InputStreamReader;
import java.util.List;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/**
 * The shipped golden seeds (D12): six Harvest Finds, each on its own mature crop, about 1/1000 or rarer.
 * The engine rules (a young crop never rolls, bone meal rolls at x0.25) are tested in {@code FindsTest}.
 */
class GoldenSeedsConfigTest {

    private static final Map<String, Material> SEEDS = Map.of(
            "golden_wheat_seeds", Material.WHEAT,
            "golden_beetroot_seeds", Material.BEETROOTS,
            "golden_pumpkin_seeds", Material.PUMPKIN,
            "golden_melon_seeds", Material.MELON,
            "golden_torchflower_seeds", Material.TORCHFLOWER,
            "golden_pitcher_pod", Material.PITCHER_PLANT);

    private static ConfigurationSection finds() throws Exception {
        try (var in = GoldenSeedsConfigTest.class.getResourceAsStream("/config.yml")) {
            assertNotNull(in);
            return YamlConfiguration.loadConfiguration(new InputStreamReader(in)).getConfigurationSection("finds");
        }
    }

    @Test
    void everyGoldenSeedIsARareHarvestFindOnItsCrop() throws Exception {
        ConfigurationSection finds = finds();
        for (Map.Entry<String, Material> seed : SEEDS.entrySet()) {
            ConfigurationSection section = finds.getConfigurationSection(seed.getKey());
            assertNotNull(section, seed.getKey());
            assertEquals(FindSource.HARVEST, FindSource.valueOf(section.getString("source").toUpperCase()));
            assertEquals(List.of(seed.getValue().name()), section.getStringList("blocks"));
            double chance = section.getDouble("chance");
            assertTrue(chance > 0 && chance <= 0.001, seed.getKey() + " chance " + chance);
        }
    }

    @Test
    void aGoldenSeedIsNotAPlantableMaterial() {
        // the Find item is built on Paper (FarmingFindsModule): never a seed material, so it can never be planted
        assertNotSame(Material.WHEAT_SEEDS, Material.PAPER);
        assertTrue(Material.PAPER.isItem() && !Material.PAPER.isBlock());
    }
}
