package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.farming.CactusImmunityListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class DesertHoeTest {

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
    void craftableAtFarming13() {
        assertEquals(Rarity.RARE, items.get("desert_hoe").rarity());
        assertEquals(13, book.find("desert_hoe").orElseThrow().level());
        assertEquals("farming", book.find("desert_hoe").orElseThrow().job().id());
        assertNotNull(server.getRecipe(book.key("desert_hoe")));
    }

    @Test
    void hasCapacityTenAffinityDesertAndCactusImmunity() {
        ItemStack hoe = items.create(items.get("desert_hoe"), 1);
        assertEquals(10, loadout.capacity(hoe));
        assertTrue(loadout.total(hoe, "affinity_desert") > 0);
        assertEquals(1, loadout.total(hoe, CactusImmunityListener.CACTUS_IMMUNITY));
    }

    @Test
    void onlyAnUnbrokenDesertHoeIsImmune() {
        ItemStack hoe = items.create(items.get("desert_hoe"), 1);
        assertTrue(new CactusImmunityListener(items, loadout, stack -> false).immune(hoe));
        assertFalse(new CactusImmunityListener(items, loadout, stack -> false)
                .immune(new ItemStack(Material.DIAMOND_HOE)));
        assertFalse(new CactusImmunityListener(items, loadout, stack -> true).immune(hoe));
    }
}
