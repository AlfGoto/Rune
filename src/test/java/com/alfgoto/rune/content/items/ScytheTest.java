package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/** The Scythe: stats, built-in 3×3 Sweep, slowness, extra wear and recipe. The harvest itself is covered by SweepTest. */
class ScytheTest {

    private ServerMock server;
    private RunePlugin plugin;
    private ItemRegistry items;
    private ToolLoadout loadout;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        items = plugin.context().get(ItemRegistry.class);
        loadout = plugin.context().get(ToolLoadout.class);
        server.getScheduler().performOneTick();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void isEpicWithCapacityEleven() {
        assertEquals(Rarity.EPIC, items.get("scythe").rarity());
        assertEquals(11, loadout.capacity(items.create(items.get("scythe"), 1)));
    }

    @Test
    void hasSweepThreeByThreeAndIsSlower() {
        var sources = loadout.sources(items.create(items.get("scythe"), 1));
        assertEquals(2, Stacking.total("sweep", sources));
        assertEquals(-20, Stacking.total("efficiency", sources));
        assertEquals(-50, Stacking.total("unbreaking", sources));
    }

    @Test
    void recipeNeedsFarmingTwenty() {
        RecipeBook book = plugin.context().get(RecipeBook.class);
        assertEquals(20, book.find("scythe").orElseThrow().level());
        assertNotNull(server.getRecipe(book.key("scythe")));
    }
}
