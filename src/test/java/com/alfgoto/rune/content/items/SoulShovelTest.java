package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.excavation.SoulStrideTask;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class SoulShovelTest {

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
    void craftableAtExcavation18() {
        assertEquals(Rarity.EPIC, items.get("soul_shovel").rarity());
        assertEquals(18, book.find("soul_shovel").orElseThrow().level());
        assertEquals("excavation", book.find("soul_shovel").orElseThrow().job().id());
        assertNotNull(server.getRecipe(book.key("soul_shovel")));
    }

    @Test
    void hasAffinitySoulSandValleyAndSoulStrideWithCapacityFourteen() {
        ItemStack shovel = items.create(items.get("soul_shovel"), 1);
        assertEquals(14, loadout.capacity(shovel));
        assertEquals(1, Stacking.total(SoulStrideTask.SOUL_STRIDE, loadout.sources(shovel)));
        assertTrue(Stacking.total("affinity_soul_sand_valley", loadout.sources(shovel)) > 0);
    }
}
