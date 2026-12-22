package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.fishing.FishingSpots;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Frequent Spots and Lasting Spots (docs/jobs/fishing.md, "Runes"). */
class SpotRunesTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        player = server.addPlayer();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private ItemStack rod(String runeId, int rank) {
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        ItemStack rod = items.create(items.get("test_fishing_rod"), 1);
        assertEquals(
                ToolLoadout.Result.INSTALLED,
                plugin.context()
                        .get(ToolLoadout.class)
                        .install(rod, plugin.context().get(RuneRegistry.class).find(runeId).orElseThrow(), rank));
        return rod;
    }

    private FishingSpots spots() {
        return plugin.context().get(FishingSpots.class);
    }

    @Test
    void frequentSpotsGives20PercentPerRank() {
        for (int rank = 1; rank <= 5; rank++) {
            player.getInventory().setItemInMainHand(rod("frequent_spots", rank));
            assertEquals(1 + 0.2 * rank, spots().frequencyFactor(player), 1e-9);
            assertEquals(1, spots().durationFactor(player), 1e-9);
        }
    }

    @Test
    void lastingSpotsGives20PercentPerRank() {
        for (int rank = 1; rank <= 5; rank++) {
            player.getInventory().setItemInMainHand(rod("lasting_spots", rank));
            assertEquals(1 + 0.2 * rank, spots().durationFactor(player), 1e-9);
            assertEquals(1, spots().frequencyFactor(player), 1e-9);
        }
    }

    @Test
    void onlyTheRodInTheMainHandCounts() {
        player.getInventory().setItemInOffHand(rod("frequent_spots", 5));
        assertEquals(1, spots().frequencyFactor(player), 1e-9);
    }
}
