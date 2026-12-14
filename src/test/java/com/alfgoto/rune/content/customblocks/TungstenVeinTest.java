package com.alfgoto.rune.content.customblocks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.gameplay.customblocks.OreVein;
import java.util.Set;
import java.util.logging.Logger;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class TungstenVeinTest {

    private static OreVein vein(String yaml) throws Exception {
        YamlConfiguration root = new YamlConfiguration();
        root.loadFromString(yaml);
        return CustomBlocksContentModule.tungstenVein(
                new CustomBlocksContentModule.Numbers(root, "tungsten_ore", Logger.getAnonymousLogger()));
    }

    @Test
    void defaultsAreDeepslateOnlyBelowMinus40() throws Exception {
        OreVein vein = vein("other: 1");
        assertEquals("tungsten_ore", vein.blockId());
        assertEquals(World.Environment.NORMAL, vein.environment());
        assertEquals(Set.of(Material.DEEPSLATE), vein.replaces());
        assertTrue(vein.maxY() < -40, "max Y must be below -40");
        assertEquals(-64, vein.minY());
        assertTrue(vein.chance() <= 0.05, "really rare");
    }

    @Test
    void configCannotRaiseTheVeinAboveMinus40() throws Exception {
        OreVein vein = vein("tungsten_ore:\n  vein-max-y: 10\n  vein-min-y: 0\n");
        assertTrue(vein.maxY() < -40);
        assertTrue(vein.minY() < -40);
    }

    @Test
    void minAboveMaxDoesNotCrash() throws Exception {
        OreVein vein = vein("tungsten_ore:\n  vein-min-y: -41\n  vein-max-y: -64\n");
        assertTrue(vein.minY() <= vein.maxY());
    }
}
