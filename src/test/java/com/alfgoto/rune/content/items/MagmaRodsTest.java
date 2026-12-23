package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.fishing.FishingLoot;
import com.alfgoto.rune.gameplay.fishing.LavaFishingModule;
import com.alfgoto.rune.gameplay.fishing.SpotFamily;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.bukkit.Location;
import org.bukkit.generator.BlockPopulator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** The Magma rods (docs/jobs/fishing/magma-rods.md). */
class MagmaRodsTest {

    private static final List<String> MAGMA = List.of("basalt_rod", "ember_rod", "firebrand_rod", "inferno_rod");

    private RunePlugin plugin;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        ServerMock server = MockBukkit.mock();
        // MockBukkit SKIPS a test on what it lacks: the player joins before the plugin loads (no getVirtualHost for
        // the pack join listener), in a world that has populators (Custom ores).
        WorldMock world = new WorldMock() {
            private final List<BlockPopulator> populators = new ArrayList<>();

            @Override
            public List<BlockPopulator> getPopulators() {
                return populators;
            }
        };
        server.addWorld(world);
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private void hold(String id) {
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        player.getInventory().setItemInMainHand(items.create(items.get(id), 1));
    }

    @Test
    void theLuckOnlyCountsInLavaAndGrowsWithTheRarity() {
        FishingLoot loot = plugin.context().get(FishingLoot.class);
        Location bobber = player.getLocation();
        double before = 0;
        for (String id : MAGMA) {
            hold(id);
            assertEquals(0, loot.luck(player, bobber, SpotFamily.OCEAN), 1e-9, id);
            assertEquals(0, loot.luck(player, bobber, SpotFamily.CAVE), 1e-9, id);
            double lava = loot.luck(player, bobber, SpotFamily.NETHER);
            assertTrue(lava > before, id);
            before = lava;
            ActiveEffects effects = plugin.context().get(ActiveEffects.class);
            assertTrue(Stacking.total(LavaFishingModule.EFFECT, effects.tool(player)) > 0, id);
        }
    }

    @Test
    void onlyTheRareAndEpicRecipesNeedEmberScales() {
        RecipeBook book = plugin.context().get(RecipeBook.class);
        Map<String, Boolean> needsScale = Map.of(
                "basalt_rod", false, "ember_rod", false, "firebrand_rod", true, "inferno_rod", true);
        needsScale.forEach((id, needs) -> assertEquals(
                needs,
                book.find(id).orElseThrow().ingredients().values().stream()
                        .anyMatch(each -> each.isRune() && each.itemId().equals("ember_scale")),
                id));
    }
}
