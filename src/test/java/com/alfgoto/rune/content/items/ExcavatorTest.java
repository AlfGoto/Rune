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

/** The Excavator: stats, built-in 3×3 Tunnel, slowness and recipe. The digging itself is covered by TunnelTest. */
class ExcavatorTest {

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
        assertEquals(Rarity.EPIC, items.get("excavator").rarity());
        assertEquals(11, loadout.capacity(items.create(items.get("excavator"), 1)));
    }

    @Test
    void hasTheFullTunnelAndIsSlower() {
        var sources = loadout.sources(items.create(items.get("excavator"), 1));
        assertEquals(3, Stacking.total("tunnel", sources));
        assertEquals(-20, Stacking.total("efficiency", sources));
    }

    @Test
    void recipeNeedsExcavationTwenty() {
        RecipeBook book = plugin.context().get(RecipeBook.class);
        assertEquals(20, book.find("excavator").orElseThrow().level());
        assertNotNull(server.getRecipe(book.key("excavator")));
    }
}
