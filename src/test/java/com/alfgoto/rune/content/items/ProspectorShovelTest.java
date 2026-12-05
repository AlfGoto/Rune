package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.finds.FindChance;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class ProspectorShovelTest {

    private ServerMock server;
    private ItemRegistry items;
    private RecipeBook book;
    private ToolLoadout loadout;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        MockBukkit.getMock().getScheduler().performOneTick();
        items = plugin.context().get(ItemRegistry.class);
        book = plugin.context().get(RecipeBook.class);
        loadout = plugin.context().get(ToolLoadout.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void craftableAtExcavation8() {
        assertEquals(Rarity.UNCOMMON, items.get("prospectors_shovel").rarity());
        assertEquals(8, book.find("prospectors_shovel").orElseThrow().level());
        assertEquals("excavation", book.find("prospectors_shovel").orElseThrow().job().id());
        assertNotNull(server.getRecipe(book.key("prospectors_shovel")));
    }

    @Test
    void findChanceIsFiftyPercentWithCapacitySix() {
        ItemStack shovel = items.create(items.get("prospectors_shovel"), 1);
        assertEquals(6, loadout.capacity(shovel));
        assertEquals(50, Stacking.total(FindChance.ID, loadout.sources(shovel)));
        assertEquals(1.5, FindChance.multiplier(50));
    }
}
