package com.alfgoto.rune.gameplay.runes;

import java.util.Locale;
import java.util.Set;

/** A place a Rune can be installed: the player, a tool type, a weapon family or an armor piece. */
public enum Fit {
    PLAYER,
    PICKAXE,
    AXE,
    SHOVEL,
    HOE,
    /** Sword-like weapons: sword, dagger, axe and trident (a Rune that fits one fits all, docs/jobs/combat-archery.md). */
    SWORD_LIKE,
    /** Bow-like weapons: bow and crossbow, later the wand (a Rune that fits one fits all, docs/jobs/combat-archery.md). */
    BOW_LIKE,
    /** Wands only (a wand is also bow-like): for a Rune that must not fit bows (Shotgun). */
    WAND,
    FISHING_ROD,
    SHIELD,
    HELMET,
    CHESTPLATE,
    LEGGINGS,
    BOOTS;

    /**
     * Everything with durability that takes Runes: every tool, weapon, rod and armor piece. For a Rune about wear
     * (Unbreaking, Mending, Renewal). Not the shield: it is vanilla. A new kind of gear is added here, so no Rune forgets it.
     */
    public static final Set<Fit> GEAR = Set.of(
            PICKAXE, AXE, SHOVEL, HOE, SWORD_LIKE, BOW_LIKE, FISHING_ROD, HELMET, CHESTPLATE, LEGGINGS, BOOTS);

    /** Lower case id, e.g. {@code fishing_rod}. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** English name, e.g. {@code Fishing Rod}. */
    public String englishName() {
        StringBuilder name = new StringBuilder();
        for (String word : id().split("_")) {
            if (!name.isEmpty()) {
                name.append(' ');
            }
            name.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return name.toString();
    }

    /** Translation key, e.g. {@code rune.fit.pickaxe}. */
    public String translationKey() {
        return "rune.fit." + id();
    }
}
