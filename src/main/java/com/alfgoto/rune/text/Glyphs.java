package com.alfgoto.rune.text;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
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
    static final Map<String, Character> JOBS = Map.of("mining", '\ue010', "woodcutting", '\ue011', "farming", '\ue014');

    /** First item glyph ({@code \ue100}); the order is the id list of {@code glyphs/ingredients.txt}. */
    static final char FIRST_ITEM = '\ue100';

    private static final Map<String, Character> ITEMS = loadItems();

    private static Map<String, Character> loadItems() {
        Map<String, Character> map = new HashMap<>();
        try (var in = Glyphs.class.getResourceAsStream("/glyphs/ingredients.txt")) {
            if (in == null) {
                return map;
            }
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            int index = 0;
            for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                if (!line.isBlank()) {
                    map.put(line.strip(), (char) (FIRST_ITEM + index++));
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return Map.copyOf(map);
    }

    /**
     * The 8×8 icon of a Rune item (white, so the text colour does not tint it), or empty when the item has none
     * (vanilla items have none: the caller shows their name). Made by {@code tools/texture-gen/v3/ingredient_glyphs.py}.
     */
    public static Optional<Component> item(String itemId) {
        Character c = ITEMS.get(itemId);
        return c == null ? Optional.empty() : Optional.of(glyph(c).color(NamedTextColor.WHITE));
    }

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
