package com.alfgoto.rune.gameplay.quests;

import java.util.Objects;
import org.bukkit.Material;

/**
 * The item a Quest card shows: a vanilla item, or a Rune item (e.g. a Rune Tool) found by id in the
 * item registry. Exactly one of the two is set.
 */
public record QuestIcon(Material material, String runeItemId) {

    public QuestIcon {
        if ((material == null) == (runeItemId == null)) {
            throw new IllegalArgumentException("A Quest icon is a vanilla item or a Rune item, not both");
        }
    }

    public static QuestIcon of(Material material) {
        return new QuestIcon(Objects.requireNonNull(material, "material"), null);
    }

    public static QuestIcon ofRuneItem(String itemId) {
        return new QuestIcon(null, Objects.requireNonNull(itemId, "itemId"));
    }
}
