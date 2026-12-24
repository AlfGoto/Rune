package com.alfgoto.rune.visuals.menu;

import com.alfgoto.rune.text.Rarity;

/**
 * A live image of the {@code rune:menus} font, drawn by {@link MenuCanvas#image}: its height is fixed in
 * the font, its x is chosen when drawing. Textures come from {@code tools/texture-gen/v3/menus.py}.
 */
public enum MenuImage {
    NOTE_COMMON('\ue110', 52),
    NOTE_UNCOMMON('\ue111', 52),
    NOTE_RARE('\ue112', 52),
    NOTE_EPIC('\ue113', 52),
    NOTE_LEGENDARY('\ue114', 52),
    ORB_0('\ue120', 31),
    ORB_1('\ue121', 31),
    ORB_2('\ue122', 31),
    ORB_3('\ue123', 31),
    ORB_4('\ue124', 31),
    ORB_5('\ue125', 31),
    ORB_6('\ue126', 31),
    ORB_7('\ue127', 31),
    ORB_8('\ue128', 31),
    ORB_9('\ue129', 31),
    ORB_10('\ue12a', 31),
    RUNES_PREVIOUS('\ue130', 18),
    RUNES_NEXT('\ue131', 18),
    JOBS_PREVIOUS('\ue132', 18),
    JOBS_NEXT('\ue133', 18),
    JOB_CARD_TOP('\ue140', 53),
    JOB_CARD_TOP_LOCKED('\ue141', 53),
    JOB_CARD_BOTTOM('\ue142', 53),
    JOB_CARD_BOTTOM_LOCKED('\ue143', 53),
    REROLL('\ue150', 18),
    GLOW_COMMON('\ue160', 168),
    GLOW_UNCOMMON('\ue161', 168),
    GLOW_RARE('\ue162', 168),
    GLOW_EPIC('\ue163', 168),
    GLOW_LEGENDARY('\ue164', 168),
    CACHE_COMMON('\ue168', 30),
    CACHE_UNCOMMON('\ue169', 30),
    CACHE_RARE('\ue16a', 30),
    CACHE_EPIC('\ue16b', 30),
    CACHE_LEGENDARY('\ue16c', 32),
    GEAR_GEM_COMMON('\ue170', 6),
    GEAR_GEM_UNCOMMON('\ue171', 7),
    GEAR_GEM_RARE('\ue172', 7),
    GEAR_GEM_EPIC('\ue173', 7),
    GEAR_GEM_LEGENDARY('\ue174', 7),
    /** The glow between the 3 inputs and the book, lit when the inputs are valid (x 59). */
    TRANSMUTATION_GLOW('\ue16d', 58),
    JOB_RIBBON_MINING('\ue180', 11),
    JOB_RIBBON_WOODCUTTING('\ue181', 11),
    JOB_RIBBON_EXCAVATION('\ue182', 11),
    JOB_RIBBON_FARMING('\ue183', 11),
    JOB_RIBBON_COMBAT('\ue184', 11),
    JOB_RIBBON_ARCHERY('\ue185', 11),
    JOB_RIBBON_AGILITY('\ue186', 11),
    JOB_RIBBON_FISHING('\ue187', 11),
    /** The Cursed reel: outside the runs of five above, which follow the Rarity order. */
    GLOW_CURSED('\ue165', 168),
    CACHE_CURSED('\ue16e', 30);

    private final char glyph;
    private final int width;

    MenuImage(char glyph, int width) {
        this.glyph = glyph;
        this.width = width;
    }

    char glyph() {
        return glyph;
    }

    /** Width of the image in pixels (the glyph advances one more). */
    public int width() {
        return width;
    }

    /** The Quest note drawn in the colour of {@code tier}. */
    public static MenuImage note(Rarity tier) {
        return values()[NOTE_COMMON.ordinal() + normal(tier)];
    }

    /** The Cache reel's frame lit in the colour of {@code rarity} (shown at the reveal). */
    public static MenuImage glow(Rarity rarity) {
        return rarity.isCursed() ? GLOW_CURSED : values()[GLOW_COMMON.ordinal() + rarity.ordinal()];
    }

    /** The Cache of {@code rarity}, drawn x2 above the reel. */
    public static MenuImage cache(Rarity rarity) {
        return rarity.isCursed() ? CACHE_CURSED : values()[CACHE_COMMON.ordinal() + rarity.ordinal()];
    }

    /** The Rarity gem drawn before the item name in the Gear Loadout title. */
    public static MenuImage gearGem(Rarity rarity) {
        return values()[GEAR_GEM_COMMON.ordinal() + normal(rarity)];
    }

    /** The index of one of the five Rarities. Quest Tiers and gear are never Cursed. */
    private static int normal(Rarity rarity) {
        if (rarity.isCursed()) {
            throw new IllegalArgumentException("No image for a Cursed Quest or gear");
        }
        return rarity.ordinal();
    }

    /** The bookmark ribbon of a Job's page, or null for a Job with no ribbon yet. */
    public static MenuImage ribbon(String jobId) {
        return switch (jobId) {
            case "mining" -> JOB_RIBBON_MINING;
            case "woodcutting" -> JOB_RIBBON_WOODCUTTING;
            case "excavation" -> JOB_RIBBON_EXCAVATION;
            case "farming" -> JOB_RIBBON_FARMING;
            case "combat" -> JOB_RIBBON_COMBAT;
            case "archery" -> JOB_RIBBON_ARCHERY;
            case "agility" -> JOB_RIBBON_AGILITY;
            case "fishing" -> JOB_RIBBON_FISHING;
            default -> null;
        };
    }

    /** The Capacity orb filled to {@code used / max}, in tenths (rounded down, never empty if anything is used). */
    public static MenuImage orb(long used, int max) {
        int step = max <= 0 ? 0 : (int) Math.min(10, used * 10 / max);
        if (used > 0 && step == 0) {
            step = 1;
        }
        return values()[ORB_0.ordinal() + step];
    }
}
