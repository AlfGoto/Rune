package com.alfgoto.rune.text;

import java.util.Map;
import java.util.Optional;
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

    /** First Rarity icon ({@code \ue000} = Common); the others follow in {@link Rarity} order. */
    static final char FIRST_RARITY = '\ue000';

    /** Job icons (a mini vanilla tool each), by Job id. A Job with no icon yet has none. */
    static final Map<String, Character> JOBS = Map.of("mining", '\ue010', "woodcutting", '\ue011');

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

    /** The Job's icon (white, like {@link #rarity}), or empty when that Job has no icon yet. */
    public static Optional<Component> job(String jobId) {
        return Optional.ofNullable(JOBS.get(jobId)).map(c -> glyph(c).color(NamedTextColor.WHITE));
    }

    /** {@code text} with the Job's icon and a space in front, or {@code text} alone when it has no icon. */
    public static Component withJobIcon(String jobId, Component text) {
        return job(jobId).<Component>map(icon -> Component.empty().append(icon).append(Component.space()).append(text))
                .orElse(text);
    }
}
