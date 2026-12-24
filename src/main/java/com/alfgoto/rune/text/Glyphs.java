package com.alfgoto.rune.text;

import java.util.Map;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

/**
 * Icons drawn with the {@code rune:glyphs} font (one character each, private-use range). The pack's
 * {@code assets/rune/font/glyphs.json} maps them; textures come from {@code tools/texture-gen/v3/icons.py}.
 */
public final class Glyphs {

    public static final Key FONT = Key.key("rune", "glyphs");

    private Glyphs() {}

    /** First Rarity icon ({@code \ue000} = Common); the others follow in {@link Rarity} order, Cursed last. */
    static final char FIRST_RARITY = '\ue000';

    /** Job icons (a mini vanilla tool each), by Job id. A Job with no icon yet has none. */
    static final Map<String, Character> JOBS =
            Map.of("mining", '\ue010', "woodcutting", '\ue011', "excavation", '\ue012', "agility", '\ue013',
                    "farming", '\ue014', "fishing", '\ue015', "combat", '\ue016', "archery", '\ue017');

    public static Component glyph(char character) {
        return Component.text(character).font(FONT);
    }

    /**
     * The Rarity's gem icon. White, so the text colour does not tint the icon's own colours
     * (bitmap glyphs are multiplied by the text colour).
     */
    public static Component rarity(Rarity rarity) {
        return glyph((char) (FIRST_RARITY + rarity.ordinal())).color(NamedTextColor.WHITE);
    }

    /**
     * {@code text} with the Job's icon (white, like {@link #rarity}) and a space in front, or {@code text}
     * alone when that Job has no icon yet.
     */
    public static Component withJobIcon(String jobId, Component text) {
        Character icon = JOBS.get(jobId);
        if (icon == null) {
            return text;
        }
        return Component.empty()
                .append(glyph(icon).color(NamedTextColor.WHITE))
                .append(Component.space())
                .append(text);
    }
}
