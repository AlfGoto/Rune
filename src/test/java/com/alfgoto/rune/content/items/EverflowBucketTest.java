package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.text.Rarity;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class EverflowBucketTest {

    private ServerMock server;
    private ItemRegistry items;
    private RecipeBook book;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        MockBukkit.getMock().getScheduler().performOneTick();
        items = plugin.context().get(ItemRegistry.class);
        book = plugin.context().get(RecipeBook.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void craftableAtFarming20() {
        assertEquals(Rarity.EPIC, items.get("everflow_bucket").rarity());
        assertEquals(20, book.find("everflow_bucket").orElseThrow().level());
        assertEquals("farming", book.find("everflow_bucket").orElseThrow().job().id());
        assertNotNull(server.getRecipe(book.key("everflow_bucket")));
    }

    @Test
    void isAPlainWaterBucketItemWithNoToolOrArmor() {
        ItemStack stack = items.create(items.get("everflow_bucket"), 1);
        assertEquals(Material.WATER_BUCKET, stack.getType());
        assertTrue(items.get("everflow_bucket").toolSpec().isEmpty());
        assertTrue(items.get("everflow_bucket").armorSpec().isEmpty());
    }
}
