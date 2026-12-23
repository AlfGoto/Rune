package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.content.jobs.FishingJobModule;
import com.alfgoto.rune.gameplay.fishing.FishingLoot;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.FishHookMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Lure and Luck of the Sea (docs/jobs/fishing.md, "Runes"). */
class LureAndLuckTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        // MockBukkit SKIPS a test on what it lacks: it has no getVirtualHost for the pack join listener.
        PlayerJoinEvent.getHandlerList().unregister(plugin);
        player = server.addPlayer();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private Rune rune(String id) {
        return plugin.context().get(RuneRegistry.class).find(id).orElseThrow();
    }

    private ItemStack rod(String itemId, String runeId, int rank) {
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        ItemStack rod = items.create(items.get(itemId), 1);
        if (runeId != null) {
            assertEquals(
                    ToolLoadout.Result.INSTALLED,
                    plugin.context().get(ToolLoadout.class).install(rod, rune(runeId), rank));
        }
        return rod;
    }

    /** A rod whose Trait binds one of the two effects, like the Swift and Lucky rods will. */
    private String traitRod(String effectId, double value) {
        String id = "test_trait_rod_" + effectId;
        plugin.context()
                .get(ItemRegistry.class)
                .register(RuneItem.tool(
                        id,
                        Rarity.COMMON,
                        ToolKind.FISHING_ROD,
                        "reed_rod",
                        new ToolSpec(0, null, 6, 2, 12, null)
                                .withTrait("test_trait", 0, TraitBinding.always(effectId, value))));
        return id;
    }

    /** Casts a line and returns the hook, with its wait range as the game would roll it. */
    private FishHookMock cast() {
        FishHookMock hook = new FishHookMock(server, UUID.randomUUID());
        hook.setWaitTime(100, 600);
        server.getPluginManager()
                .callEvent(new PlayerFishEvent(player, null, hook, PlayerFishEvent.State.FISHING));
        return hook;
    }

    private void assertWait(int min, int max) {
        FishHookMock hook = cast();
        assertEquals(min, hook.getMinWaitTime(), "min wait");
        assertEquals(max, hook.getMaxWaitTime(), "max wait");
    }

    @Test
    void theyAreFishingRunesWithFiveRanks() {
        for (String id : new String[] {"lure", "luck_of_the_sea"}) {
            assertEquals(Optional.of(FishingJobModule.FISHING), rune(id).job(), id);
            assertEquals(5, rune(id).maxRank().orElseThrow(), id);
        }
        assertEquals(Rarity.COMMON, rune("lure").rarity());
        assertEquals(Rarity.RARE, rune("luck_of_the_sea").rarity());
    }

    @Test
    void lureCutsTheWaitBy10PercentPerRank() {
        for (int rank = 1; rank <= 5; rank++) {
            player.getInventory().setItemInMainHand(rod("test_fishing_rod", "lure", rank));
            assertWait(100 - 10 * rank, 600 - 60 * rank);
        }
    }

    @Test
    void aRodWithoutBiteSpeedKeepsTheVanillaWait() {
        player.getInventory().setItemInMainHand(rod("test_fishing_rod", null, 0));
        assertWait(100, 600);
    }

    @Test
    void theRodAndLureAddUp() {
        player.getInventory().setItemInMainHand(rod(traitRod("bite_speed", 20), "lure", 3));
        assertWait(50, 300);
    }

    @Test
    void aBiteIsNeverInstant() {
        player.getInventory().setItemInMainHand(rod(traitRod("bite_speed", 90), "lure", 5));
        assertWait(20, 120);
    }

    @Test
    void luckOfTheSeaGives10PercentLuckPerRank() {
        FishingLoot loot = plugin.context().get(FishingLoot.class);
        for (int rank = 1; rank <= 5; rank++) {
            player.getInventory().setItemInMainHand(rod("test_fishing_rod", "luck_of_the_sea", rank));
            assertEquals(0.1 * rank, loot.luck(player), 1e-9);
        }
    }

    @Test
    void theRodAndLuckOfTheSeaAddUp() {
        player.getInventory().setItemInMainHand(rod(traitRod("fishing_luck", 20), "luck_of_the_sea", 3));
        assertEquals(0.5, plugin.context().get(FishingLoot.class).luck(player), 1e-9);
    }

    @Test
    void onlyTheRodInTheMainHandCounts() {
        player.getInventory().setItemInOffHand(rod("test_fishing_rod", "lure", 5));
        assertWait(100, 600);
        player.getInventory().setItemInOffHand(rod("test_fishing_rod", "luck_of_the_sea", 5));
        assertTrue(plugin.context().get(FishingLoot.class).luck(player) == 0);
    }
}
