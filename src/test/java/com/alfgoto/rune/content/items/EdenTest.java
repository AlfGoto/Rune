package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class EdenTest {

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
    void craftableFromBothRelics() {
        assertEquals(Rarity.LEGENDARY, items.get("eden").rarity());
        var recipe = book.find("eden").orElseThrow();
        assertEquals("farming", recipe.job().id());
        assertFalse(recipe.blueprint());
        assertEquals("harvest_moon", recipe.ingredients().get('M').itemId());
        assertEquals("verdant_heart", recipe.ingredients().get('V').itemId());
        assertNotNull(server.getRecipe(book.key("eden")));
    }

    @Test
    void fullTraitValues() {
        ItemStack eden = items.create(items.get("eden"), 1);
        var sources = loadout.sources(eden);
        assertEquals(16, Stacking.total(HarvestMoonModule.EFFECT_ID, sources));
        assertEquals(15, Stacking.total(HarvestMoonModule.COOLDOWN_ID, sources));
        assertEquals(8, Stacking.total(VerdantHeartModule.EFFECT_ID, sources));
    }
}
