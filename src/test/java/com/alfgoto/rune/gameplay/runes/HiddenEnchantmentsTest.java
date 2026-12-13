package com.alfgoto.rune.gameplay.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

/** The hidden enchantment helper (D46): set, hidden from the tooltip, removed. */
class HiddenEnchantmentsTest {

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void setsHidesAndRemoves() {
        ItemStack chest = new ItemStack(Material.IRON_CHESTPLATE);
        assertTrue(HiddenEnchantments.apply(chest, Enchantment.THORNS, 2));
        assertEquals(2, chest.getEnchantmentLevel(Enchantment.THORNS));
        assertTrue(chest.getData(DataComponentTypes.TOOLTIP_DISPLAY)
                .hiddenComponents()
                .contains(DataComponentTypes.ENCHANTMENTS));
        assertFalse(HiddenEnchantments.apply(chest, Enchantment.THORNS, 2));
        assertTrue(HiddenEnchantments.apply(chest, Enchantment.THORNS, 0));
        assertEquals(0, chest.getEnchantmentLevel(Enchantment.THORNS));
        TooltipDisplay display = chest.getData(DataComponentTypes.TOOLTIP_DISPLAY);
        assertTrue(display == null || !display.hiddenComponents().contains(DataComponentTypes.ENCHANTMENTS));
    }

    @Test
    void keepsLootEnchantment() {
        ItemStack chest = new ItemStack(Material.IRON_CHESTPLATE);
        chest.addUnsafeEnchantment(Enchantment.THORNS, 3);
        assertFalse(HiddenEnchantments.apply(chest, Enchantment.THORNS, 0));
        assertEquals(3, chest.getEnchantmentLevel(Enchantment.THORNS));
    }

    @Test
    void runeRemovalClearsUnwornPiece() {
        ItemStack chest = new ItemStack(Material.IRON_CHESTPLATE);
        HiddenEnchantments hidden = new HiddenEnchantments(null);
        hidden.bind("thorns", Enchantment.THORNS);
        HiddenEnchantments.apply(chest, Enchantment.THORNS, 1);
        hidden.onLoadoutChange(new LoadoutChangeEvent(new LoadoutChange(null, chest, null, 1, 0)));
        assertEquals(0, chest.getEnchantmentLevel(Enchantment.THORNS));
    }
}
