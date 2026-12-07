package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.excavation.FrostWalkerListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class FrostShovelTest {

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
    void craftableAtExcavation14() {
        assertEquals(Rarity.RARE, items.get("frost_shovel").rarity());
        assertEquals(14, book.find("frost_shovel").orElseThrow().level());
        assertEquals("excavation", book.find("frost_shovel").orElseThrow().job().id());
        assertNotNull(server.getRecipe(book.key("frost_shovel")));
    }

    @Test
    void hasAffinityFrozenPeaksAndFrostWalkerWithCapacityTen() {
        ItemStack shovel = items.create(items.get("frost_shovel"), 1);
        assertEquals(10, loadout.capacity(shovel));
        assertEquals(2, Stacking.total(FrostWalkerListener.FROST_WALKER, loadout.sources(shovel)));
        assertEquals(1, loadout.sources(shovel).stream()
                .filter(s -> s.effectId().equals("affinity_frozen_peaks")).count());
    }
}
