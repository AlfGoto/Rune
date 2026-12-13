package com.alfgoto.rune.gameplay.playerrunes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.storage.ItemStackCodec;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

/** The ItemStack text codec used by Ender Pocket to keep the extra rows. */
class EnderPocketTest {

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void codecKeepsItemsAndEmptySlots() {
        ItemStack[] items = new ItemStack[27];
        items[0] = new ItemStack(Material.DIAMOND, 5);
        items[26] = new ItemStack(Material.STONE, 64);
        ItemStack[] back = ItemStackCodec.decode(ItemStackCodec.encode(items));
        assertEquals(27, back.length);
        assertEquals(new ItemStack(Material.DIAMOND, 5), back[0]);
        assertEquals(new ItemStack(Material.STONE, 64), back[26]);
        assertEquals(Material.AIR, back[1] == null ? Material.AIR : back[1].getType());
    }
}
