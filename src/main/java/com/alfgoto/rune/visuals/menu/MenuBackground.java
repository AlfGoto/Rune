package com.alfgoto.rune.visuals.menu;

/**
 * A menu's v3 background (docs/art-direction.md, "Menus"): one 176x222 glyph of the {@code rune:menus} font,
 * drawn over the whole 6-row chest window by {@link MenuCanvas}. Textures and slot layouts come from
 * {@code tools/texture-gen/v3/menus.py}.
 */
public enum MenuBackground {
    CODEX('\ue100'),
    RUNES('\ue101'),
    QUESTS('\ue102'),
    JOBS('\ue103'),
    REEL('\ue104'),
    /** Gear Loadout with 1 to 5 open sockets: the item in a niche, the other sockets sealed. */
    GEAR_1('\ue105'),
    GEAR_2('\ue106'),
    GEAR_3('\ue107'),
    GEAR_4('\ue108'),
    GEAR_5('\ue109'),
    /** The Codex Job page: an open Codex page with the Job header and 4 unlock rows. */
    CODEX_JOB('\ue10a'),
    /** The Transmutation menu: an enchanting table room with 3 inputs, a book and 1 output. */
    TRANSMUTATION('\ue10b');

    /** Every background is a full 6-row chest window. */
    public static final int ROWS = 6;

    /** Width of the window texture; a bitmap glyph advances its width + 1. */
    static final int WIDTH = 176;

    private final char glyph;

    MenuBackground(char glyph) {
        this.glyph = glyph;
    }

    char glyph() {
        return glyph;
    }

    /** The Gear Loadout background with {@code slots} open sockets (kept between 1 and 5). */
    public static MenuBackground gear(int slots) {
        return values()[GEAR_1.ordinal() + Math.max(1, Math.min(5, slots)) - 1];
    }
}
