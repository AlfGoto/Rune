package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.HeldTraits;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class OceanHoeTest {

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
    void craftableAtFarming12() {
        assertEquals(Rarity.RARE, items.get("ocean_hoe").rarity());
        assertEquals(12, book.find("ocean_hoe").orElseThrow().level());
        assertEquals("farming", book.find("ocean_hoe").orElseThrow().job().id());
        assertNotNull(server.getRecipe(book.key("ocean_hoe")));
    }

    @Test
    void hasAffinityOceanAndNoWaterPenaltyWithCapacityTen() {
        ItemStack hoe = items.create(items.get("ocean_hoe"), 1);
        assertEquals(10, loadout.capacity(hoe));
        assertEquals(1, Stacking.total(HeldTraits.NO_WATER_PENALTY, loadout.sources(hoe)));
        assertEquals(1, loadout.sources(hoe).stream()
                .filter(s -> s.effectId().equals(BiomePickaxeTraits.AFFINITY_OCEAN)).count());
    }
}
