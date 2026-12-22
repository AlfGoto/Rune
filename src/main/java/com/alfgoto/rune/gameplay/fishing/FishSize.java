package com.alfgoto.rune.gameplay.fishing;

import com.alfgoto.rune.text.Rarity;
import com.alfgoto.rune.text.Text;
import java.util.Locale;

/** The size of a fished fish. The size is its Rarity: bigger is rarer ({@code docs/jobs/fishing.md}, "Fish"). */
public enum FishSize {
    SMALL(Rarity.COMMON, "Small"),
    MEDIUM(Rarity.UNCOMMON, "Medium"),
    BIG(Rarity.RARE, "Big"),
    HUGE(Rarity.EPIC, "Huge"),
    GIANT(Rarity.LEGENDARY, "Giant");

    private final Rarity rarity;
    private final String englishName;

    FishSize(Rarity rarity, String englishName) {
        this.rarity = rarity;
        this.englishName = englishName;
    }

    public Rarity rarity() {
        return rarity;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String englishName() {
        return englishName;
    }

    /** Translation key of the size name, e.g. {@code rune.fish_size.small}. */
    public String translationKey() {
        return Text.key("fish_size", id());
    }
}
