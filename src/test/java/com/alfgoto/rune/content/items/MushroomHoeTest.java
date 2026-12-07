package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.farming.UndergroundNightVisionListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class MushroomHoeTest {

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
    void craftableAtFarming18() {
        assertEquals(Rarity.EPIC, items.get("mushroom_hoe").rarity());
        assertEquals(18, book.find("mushroom_hoe").orElseThrow().level());
        assertEquals("farming", book.find("mushroom_hoe").orElseThrow().job().id());
        assertNotNull(server.getRecipe(book.key("mushroom_hoe")));
    }

    @Test
    void hasAffinityAndNightVisionTraitWithCapacityFourteen() {
        ItemStack hoe = items.create(items.get("mushroom_hoe"), 1);
        assertEquals(14, loadout.capacity(hoe));
        assertEquals(1, Stacking.total(UndergroundNightVisionListener.TRAIT, loadout.sources(hoe)));
        assertEquals(1, loadout.sources(hoe).stream()
                .filter(s -> s.effectId().equals("affinity_mushroom_fields")).count());
    }
}
