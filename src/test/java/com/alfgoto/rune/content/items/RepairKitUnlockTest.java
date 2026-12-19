package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.InputStreamReader;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** The Repair Kit recipe unlocks at Mining Level 2, and the level lives in the config. */
class RepairKitUnlockTest {

    @Test
    void shippedConfigUnlocksAtLevelTwo() throws Exception {
        try (var in = RepairKitUnlockTest.class.getResourceAsStream("/config.yml")) {
            assertNotNull(in);
            var config = YamlConfiguration.loadConfiguration(new InputStreamReader(in));
            assertEquals(2, config.getInt("repair-kit.unlock-level", -1));
        }
    }

    @Test
    void defaultIsLevelTwo() {
        assertEquals(2, RepairKitModule.DEFAULT_UNLOCK_LEVEL);
    }
}
