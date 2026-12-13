package com.alfgoto.rune.storage;

import java.util.Base64;
import org.bukkit.inventory.ItemStack;

/**
 * Foundations: turns items into a string for {@link PlayerStorage} (values are strings) and back. Uses Paper's
 * item bytes, so every component (Rune data, names, enchantments) survives. Empty slots stay {@code AIR}.
 */
public final class ItemStackCodec {

    private ItemStackCodec() {}

    /** The items as Base64 text. */
    public static String encode(ItemStack[] items) {
        return Base64.getEncoder().encodeToString(ItemStack.serializeItemsAsBytes(items));
    }

    /** The items of {@link #encode}. */
    public static ItemStack[] decode(String text) {
        return ItemStack.deserializeItemsFromBytes(Base64.getDecoder().decode(text));
    }
}
