package com.alfgoto.rune.text;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.junit.jupiter.api.Test;

class TextTest {

    private static JsonObject load(String language) throws IOException {
        return LangFiles.merged(language);
    }

    @Test
    void translatableHasEnglishFallback() {
        TranslatableComponent c = Text.translatable("rune.test.key", "Hello");
        assertEquals("rune.test.key", c.key());
        assertEquals("Hello", c.fallback());
    }

    @Test
    void translatableKeepsArguments() {
        TranslatableComponent c = Text.translatable("rune.test.arg", "Hi %s", Component.text("Alf"));
        assertEquals(1, c.arguments().size());
    }

    @Test
    void keyFollowsNamespace() {
        assertEquals("rune.rarity.epic", Text.key("rarity", "epic"));
    }

    @Test
    void rarityNameIsTranslatableColouredWithFallback() {
        for (Rarity rarity : Rarity.values()) {
            TranslatableComponent c = Text.rarityName(rarity);
            assertEquals(rarity.translationKey(), c.key());
            assertEquals(rarity.englishName(), c.fallback());
            assertEquals(rarity.color(), c.color());
        }
    }

    @Test
    void everyRarityHasADistinctColour() {
        Set<Object> colours = new HashSet<>();
        for (Rarity rarity : Rarity.values()) {
            assertTrue(colours.add(rarity.color()), rarity.name());
        }
    }

    @Test
    void glyphUsesGlyphFont() {
        assertEquals(Glyphs.FONT, Glyphs.glyph('\ue000').font());
    }

    @Test
    void languageFilesHaveTheSameKeys() throws IOException {
        assertEquals(load("en_us").keySet(), load("fr_fr").keySet());
    }

    @Test
    void englishFileMatchesRarityFallbacks() throws IOException {
        JsonObject en = load("en_us");
        for (Rarity rarity : Rarity.values()) {
            assertEquals(rarity.englishName(), en.get(rarity.translationKey()).getAsString());
        }
    }

    @Test
    void rarityLineIsIconSpaceThenName() {
        for (Rarity rarity : Rarity.values()) {
            Component line = Text.rarityLine(rarity);
            TextComponent icon = (TextComponent) line.children().get(0);
            assertEquals(String.valueOf((char) ('\ue000' + rarity.ordinal())), icon.content());
            assertEquals(Glyphs.FONT, icon.font());
            assertEquals(NamedTextColor.WHITE, icon.color());
            assertEquals(rarity.translationKey(), ((TranslatableComponent) line.children().get(2)).key());
        }
    }

    @Test
    void jobIconsAreInTheGlyphFont() throws IOException {
        String font;
        try (var in = TextTest.class.getResourceAsStream("/pack/assets/rune/font/glyphs.json")) {
            font = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
        for (var job : Glyphs.JOBS.entrySet()) {
            TextComponent icon = (TextComponent) Glyphs.job(job.getKey()).orElseThrow();
            assertEquals(String.valueOf(job.getValue()), icon.content());
            assertEquals(Glyphs.FONT, icon.font());
            assertEquals(NamedTextColor.WHITE, icon.color());
            String escaped = String.format("\\u%04x", (int) job.getValue());
            assertTrue(font.contains(escaped) || font.contains(String.valueOf(job.getValue())),
                    job.getKey() + " icon is not in glyphs.json");
        }
    }

    @Test
    void aJobWithNoIconKeepsItsTextAlone() {
        Component text = Component.text("Farming");
        assertTrue(Glyphs.job("farming").isEmpty());
        assertEquals(text, Glyphs.withJobIcon("farming", text));
        assertEquals(3, Glyphs.withJobIcon("mining", text).children().size());
    }
}
