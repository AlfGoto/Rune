package com.alfgoto.rune.text;

import java.util.List;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

/**
 * The five Rarities shared by Runes, gear, Rune Caches and Quest Tiers, plus the Cursed tier.
 * This is the only place that maps a Rarity to its colour.
 *
 * <p><b>{@link #CURSED} is not one of the five Rarities</b> (docs/cursed-runes/tier-and-cache.md). Only Cursed
 * Runes and the Cursed Cache have it. Anything that picks, counts or lists Rarities uses {@link #normal()},
 * never {@code values()}.
 */
public enum Rarity {
    COMMON("common", "Common", NamedTextColor.WHITE),
    UNCOMMON("uncommon", "Uncommon", NamedTextColor.GREEN),
    RARE("rare", "Rare", NamedTextColor.AQUA),
    EPIC("epic", "Epic", NamedTextColor.LIGHT_PURPLE),
    LEGENDARY("legendary", "Legendary", NamedTextColor.GOLD),
    /** Its own tier, outside the five. Keep it last. */
    CURSED("cursed", "Cursed", TextColor.color(0xE8323C));

    private static final List<Rarity> NORMAL = List.of(COMMON, UNCOMMON, RARE, EPIC, LEGENDARY);

    private final String id;
    private final String englishName;
    private final TextColor color;

    Rarity(String id, String englishName, TextColor color) {
        this.id = id;
        this.englishName = englishName;
        this.color = color;
    }

    public String id() {
        return id;
    }

    public String englishName() {
        return englishName;
    }

    public TextColor color() {
        return color;
    }

    /** The five Rarities, lowest first: Common to Legendary. Never Cursed. */
    public static List<Rarity> normal() {
        return NORMAL;
    }

    /** True for {@link #CURSED}. */
    public boolean isCursed() {
        return this == CURSED;
    }

    /** The Rarity with this id (case-insensitive), or {@code null} when there is none. Never Cursed. */
    public static Rarity fromId(String id) {
        Rarity rarity = fromIdOrCursed(id);
        return rarity == CURSED ? null : rarity;
    }

    /** Same as {@link #fromId}, but {@code cursed} is accepted too (giving a Cursed Cache). */
    public static Rarity fromIdOrCursed(String id) {
        for (Rarity rarity : values()) {
            if (rarity.id.equalsIgnoreCase(id)) {
                return rarity;
            }
        }
        return null;
    }

    /** Translation key of the Rarity name, e.g. {@code rune.rarity.common}. */
    public String translationKey() {
        return Text.key("rarity", id);
    }
}
