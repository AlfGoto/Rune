package com.alfgoto.rune.visuals.lore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.RankValues;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.runes.CapacityCost;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.text.Rarity;
import com.alfgoto.rune.visuals.itemrendering.ItemRenderer;
import com.alfgoto.rune.visuals.menu.MenuFont;
import com.google.gson.JsonObject;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

class LoreLinesTest {

    private ItemRegistry registry;
    private RuneRegistry runes;

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        registry = new ItemRegistry(plugin);
        runes = new RuneRegistry(plugin, registry, new CapacityCost(RuneConfig.defaults()));
        add("efficiency", Rarity.COMMON, 8, 8, 5);
        add("fortune", Rarity.UNCOMMON, 15, 15, 3);
        add("smelt", Rarity.RARE, 25, 25, 3);
        add("unbreaking", Rarity.COMMON, 20, 20, 3);
        registry.addRedrawer(new ItemRenderer(runes, registry::toolStats));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private void add(String id, Rarity rarity, double base, double perRank, int max) {
        runes.register(new Rune(
                new RuneItem(id, rarity, Material.PAPER, id),
                Effect.builder(id, EffectTriggers.BLOCK_BREAK).does(c -> {}).with(base, perRank, max),
                Set.of(Fit.PICKAXE, Fit.AXE, Fit.SHOVEL)));
    }

    private List<Component> lore(String id, int rank) {
        ItemStack stack = runes.create(runes.get(id), rank);
        return stack.getItemMeta().lore();
    }

    /** The width of a pack line once its positional arguments are replaced by 000.0. */
    private static int packWidth(String line) {
        return MenuFont.NORMAL.width(line.replaceAll("%\\d\\$s", "000.0").replace("%%", "%"));
    }

    @Test
    void efficiencyDescriptionShowsTheValueOfItsRank() {
        for (int rank : new int[] {1, 3}) {
            List<Component> lore = lore("efficiency", rank);
            // Rarity, description line(s), empty line, Rank, Capacity Cost, Fits
            TranslatableComponent first = (TranslatableComponent) lore.get(1);
            assertEquals("rune.item.efficiency.desc.0", first.key());
            assertEquals(NamedTextColor.GRAY, first.color());
            assertEquals(
                    Component.text(String.valueOf(8 * rank)).color(NamedTextColor.WHITE),
                    first.arguments().get(0).asComponent());
        }
    }

    @Test
    void descriptionFollowsTheRuneValuesWhenTheConfigChanges() {
        // A Rune built from other numbers (as if runes.speed.efficiency.per-rank were 5): the line follows them.
        RunePlugin plugin = (RunePlugin) MockBukkit.getMock().getPluginManager().getPlugin("Rune");
        ItemRegistry otherItems = new ItemRegistry(plugin);
        RuneRegistry other = new RuneRegistry(plugin, otherItems, new CapacityCost(RuneConfig.defaults()));
        other.register(new Rune(
                new RuneItem("efficiency", Rarity.COMMON, Material.PAPER, "efficiency"),
                Effect.builder("efficiency", EffectTriggers.BLOCK_BREAK).does(c -> {}).with(5, 5, 5),
                Set.of(Fit.PICKAXE)));
        otherItems.addRedrawer(new ItemRenderer(other, otherItems::toolStats));
        TranslatableComponent first = (TranslatableComponent)
                other.create(other.get("efficiency"), 3).getItemMeta().lore().get(1);
        assertEquals(Component.text("15").color(NamedTextColor.WHITE), first.arguments().get(0).asComponent());
    }

    @Test
    void descriptionIsFollowedByAnEmptyLineThenTheStats() {
        List<Component> lore = lore("smelt", 3);
        int lines = LoreLines.find("rune.item.smelt.desc").orElseThrow().count();
        assertEquals(Component.empty(), lore.get(1 + lines));
        assertEquals("rune.item.lore.max_rank", ((TranslatableComponent) lore.get(2 + lines)).key());
        TranslatableComponent smelt = (TranslatableComponent) lore.get(1);
        assertEquals(
                Component.text("75").color(NamedTextColor.WHITE), smelt.arguments().get(0).asComponent());
    }

    @Test
    void runeWithoutDescriptionKeyShowsNoDescriptionLine() {
        add("quiet", Rarity.COMMON, 5, 5, 3); // no .desc key in the lang files
        List<Component> lore = lore("quiet", 1);
        assertEquals(3, lore.size(), lore.toString()); // Rarity, Capacity Cost, Fits (rank 1 of 3: no rank line)
        assertEquals("rune.item.lore.capacity_cost", ((TranslatableComponent) lore.get(1)).key());
    }

    @Test
    void descriptionsHaveTheSameLineCountInEveryLanguageAndFitTheWidth() {
        for (String key : List.of("rune.item.efficiency.desc", "rune.item.fortune.desc", "rune.item.smelt.desc")) {
            LoreLines.Wrapped wrapped = LoreLines.find(key).orElseThrow();
            assertEquals(wrapped.parts().get("en_us").size(), wrapped.parts().get("fr_fr").size(), key);
            wrapped.parts().forEach((language, lines) -> {
                for (String line : lines) {
                    assertTrue(packWidth(line) <= LoreLines.MAX_WIDTH, key + " " + language + ": " + line);
                    assertFalse(line.isEmpty(), key + " " + language + " has an empty line");
                }
            });
        }
    }

    @Test
    void fortuneIsOnTwoLinesInBothLanguages() {
        LoreLines.Wrapped fortune = LoreLines.find("rune.item.fortune.desc").orElseThrow();
        assertEquals(2, fortune.count());
        assertEquals(List.of("%1$s%% chance of", "one extra drop"), fortune.parts().get("en_us"));
        LoreLines.Wrapped smelt = LoreLines.find("rune.item.smelt.desc").orElseThrow();
        assertEquals(2, smelt.count());
        assertEquals(
                "%1$s%% chance to smelt or cook your drops", String.join(" ", smelt.parts().get("en_us")));
    }

    @Test
    void smeltIsOnTwoBalancedLinesInBothLanguages() {
        LoreLines.Wrapped smelt = LoreLines.find("rune.item.smelt.desc").orElseThrow();
        assertEquals(2, smelt.count());
        for (List<String> lines : smelt.parts().values()) {
            assertTrue(Math.abs(packWidth(lines.get(0)) - packWidth(lines.get(1))) < 60, lines.toString());
        }
    }

    @Test
    void longFrenchTextWrapsWithinTheLimitAndEnglishGetsTheSameCount() {
        String fr = "{value} % de chances de faire fondre ce que tu mines, et {radius} blocs autour de toi"
                + " sont aussi touchés pendant {cooldown} secondes";
        String en = "{value}% chance to smelt what you mine";
        LoreLines.Wrapped wrapped = LoreLines.wrap("rune.item.x.desc", Map.of("fr_fr", fr, "en_us", en));
        int count = wrapped.count();
        assertTrue(count >= 2);
        assertEquals(count, wrapped.parts().get("fr_fr").size());
        assertEquals(count, wrapped.parts().get("en_us").size());
        for (String line : wrapped.parts().get("fr_fr")) {
            assertTrue(packWidth(line) <= LoreLines.MAX_WIDTH, line);
        }
        // Balanced: no line of the English text is empty even though it is short.
        for (String line : wrapped.parts().get("en_us")) {
            assertFalse(line.isEmpty());
        }
        // Fixed placeholder order: value, cooldown, then alphabetical.
        assertEquals(List.of("value", "cooldown", "radius"), wrapped.placeholders());
        String all = String.join(" ", wrapped.parts().get("fr_fr"));
        assertTrue(all.contains("%1$s %%"), all); // the % stays with its number
        assertTrue(all.contains("%3$s blocs"), all);
    }

    @Test
    void percentSignIsNeverAloneOnALine() {
        for (String line : LoreLines.split("{value} % de chances de faire fondre ce que tu mines", 3)) {
            assertFalse(line.startsWith("%"), line);
        }
    }

    @Test
    void unknownPlaceholderIsALoadError() {
        Rune efficiency = runes.get("efficiency");
        List<String> errors = LoreLines.missing("rune.item.efficiency.desc", List.of("value", "radius"), efficiency);
        assertEquals(1, errors.size());
        assertTrue(errors.get(0).contains("rune.item.efficiency.desc"));
        assertTrue(errors.get(0).contains("{radius}"));
        assertTrue(LoreLines.validate(runes.all()).isEmpty(), "the real descriptions only use provided values");
    }

    @Test
    void aRuneCanDeclareExtraNamedValuesAndActiveRunesGetCooldown() {
        Rune efficiency = runes.get("efficiency").withDescriptionValue("radius", RankValues.of(2, 1));
        assertEquals(Map.of("value", 24.0, "radius", 4.0), efficiency.descriptionValues(3));
    }

    @Test
    void numbersHaveNoTrailingZeroAndAtMostOneDecimal() {
        assertEquals("8", LoreLines.number(8));
        assertEquals("8", LoreLines.number(8.0));
        assertEquals("12.5", LoreLines.number(12.5));
        assertEquals("12.3", LoreLines.number(12.26));
        assertEquals("13", LoreLines.number(12.96));
        assertEquals("0", LoreLines.number(0.04));
        assertEquals("100", LoreLines.number(100));
    }

    @Test
    void packGetsOneKeyPerPartInEveryLanguage() {
        JsonObject en = new JsonObject();
        LoreLines.addPackKeys("en_us", en);
        JsonObject fr = new JsonObject();
        LoreLines.addPackKeys("fr_fr", fr);
        assertEquals("Mines %1$s%% faster", en.get("rune.item.efficiency.desc.0").getAsString().replace("  ", " "));
        assertEquals(en.keySet(), fr.keySet());
    }

    @Test
    void fitsAreWrappedInLinesNoWiderThanTheLimit() {
        List<String> all = List.of(
                "rune.fit.player", "rune.fit.pickaxe", "rune.fit.axe", "rune.fit.shovel", "rune.fit.sword_like",
                "rune.fit.bow_like", "rune.fit.fishing_rod", "rune.fit.chestplate", "rune.fit.leggings");
        List<List<String>> lines = LoreLines.wrapList("rune.item.lore.fits", all);
        assertTrue(lines.size() >= 2);
        assertEquals(all, lines.stream().flatMap(List::stream).toList());
        JsonObject en;
        try (java.io.Reader reader = new java.io.InputStreamReader(
                LoreLinesTest.class.getResourceAsStream("/lang/en_us/item_rendering.json"),
                java.nio.charset.StandardCharsets.UTF_8)) {
            en = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        for (int i = 0; i < lines.size(); i++) {
            String line = String.join(", ", lines.get(i).stream().map(k -> en.get(k).getAsString()).toList());
            if (i < lines.size() - 1) {
                line += ",";
            }
            if (i == 0) {
                line = en.get("rune.item.lore.fits").getAsString().replace("%s", line);
            }
            assertTrue(LoreLines.width(line) <= LoreLines.MAX_WIDTH, line);
        }
    }
}
