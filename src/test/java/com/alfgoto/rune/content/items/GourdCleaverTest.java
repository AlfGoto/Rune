package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ToolMastery;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class GourdCleaverTest {

    private ServerMock server;
    private ItemRegistry items;
    private RecipeBook book;
    private ToolLoadout loadout;
    private ToolMastery mastery;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        MockBukkit.getMock().getScheduler().performOneTick();
        items = plugin.context().get(ItemRegistry.class);
        book = plugin.context().get(RecipeBook.class);
        loadout = plugin.context().get(ToolLoadout.class);
        mastery = plugin.context().get(ToolMastery.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void craftableAtFarming15() {
        assertEquals(Rarity.RARE, items.get("gourd_cleaver").rarity());
        assertEquals(15, book.find("gourd_cleaver").orElseThrow().level());
        assertEquals("farming", book.find("gourd_cleaver").orElseThrow().job().id());
        assertNotNull(server.getRecipe(book.key("gourd_cleaver")));
    }

    @Test
    void hasGourdVeinOfSixteenAndCapacityTen() {
        ItemStack cleaver = items.create(items.get("gourd_cleaver"), 1);
        assertEquals(10, loadout.capacity(cleaver));
        assertEquals(16, Stacking.total(GourdVeinListener.EFFECT_ID, loadout.sources(cleaver)));
    }

    @Test
    void masteryCountsGourdsEvery500NotLogs() {
        var cleaver = items.get("gourd_cleaver");
        assertTrue(mastery.counts(cleaver, com.alfgoto.rune.gameplay.items.ToolKind.AXE, Material.PUMPKIN));
        assertTrue(mastery.counts(cleaver, com.alfgoto.rune.gameplay.items.ToolKind.AXE, Material.MELON));
        assertFalse(mastery.counts(cleaver, com.alfgoto.rune.gameplay.items.ToolKind.AXE, Material.OAK_LOG));
        ItemStack stack = items.create(cleaver, 1);
        assertEquals(500, mastery.status(stack).orElseThrow().perCapacity());
    }
}
