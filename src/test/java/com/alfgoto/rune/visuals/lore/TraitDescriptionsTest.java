package com.alfgoto.rune.visuals.lore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.items.ArmorSpec;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.text.LangFiles;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

/** Trait descriptions on Rune Tools and Rune Armor: {@code rune.trait.<id>.desc}, numbers from the config. */
class TraitDescriptionsTest {

    private ItemRegistry items;

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        items = plugin.context().get(ItemRegistry.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void everyTraitOfARegisteredItemHasADescriptionInEveryLanguageWithAllItsValues() {
        List<String> errors = LoreLines.validateTraits(items.all());
        assertTrue(errors.isEmpty(), String.join("\n", errors));
    }

    @Test
    void everyRegisteredTraitIsCheckedByThatTest() {
        // Guards the guard: real gear with a Trait exists, so the check above is not an empty loop.
        long withTrait = items.all().stream()
                .filter(i -> i.toolSpec().flatMap(ToolSpec::traitId).isPresent()
                        || i.armorSpec().flatMap(ArmorSpec::traitId).isPresent())
                .count();
        assertTrue(withTrait > 50, "Traits found: " + withTrait);
    }

    @Test
    void everyDescriptionFitsInTwoLinesInEveryLanguage() {
        List<String> tooLong = new ArrayList<>();
        for (RuneItem item : items.all()) {
            String trait = item.toolSpec()
                    .flatMap(ToolSpec::traitId)
                    .or(() -> item.armorSpec().flatMap(ArmorSpec::traitId))
                    .orElse(null);
            if (trait == null) {
                continue;
            }
            String key = "rune.trait." + trait + ".desc";
            LoreLines.find(key).ifPresent(wrapped -> {
                String problem = key + " (" + wrapped.count() + " lines)";
                if (wrapped.count() > 2 && !tooLong.contains(problem)) {
                    tooLong.add(problem);
                }
            });
        }
        assertTrue(tooLong.isEmpty(), "More than 2 lines: " + tooLong);
    }

    @Test
    void theDescriptionIsRightUnderTheTraitLineWithTheConfigNumbers() {
        List<Component> lore = items.create(items.get("fiery_pickaxe"), 1).getItemMeta().lore();
        int trait = indexOf(lore, "rune.item.lore.trait.fiery_pickaxe.0");
        TranslatableComponent desc = (TranslatableComponent) lore.get(trait + traitLineCount("fiery_pickaxe"));
        assertEquals("rune.trait.fiery_pickaxe.desc.0", desc.key());
        assertEquals(NamedTextColor.GRAY, desc.color());
        // {affinity} then {smelt}: tools.traits.affinity (10) and tools.traits.fiery-smelt (25)
        assertEquals(
                Component.text("10").color(NamedTextColor.WHITE),
                desc.arguments().get(0).asComponent());
        assertEquals(
                Component.text("25").color(NamedTextColor.WHITE),
                desc.arguments().get(1).asComponent());
    }

    @Test
    void theDescriptionFollowsTheValuesOfTheItem() {
        // A tool built from other numbers (as if tools.traits.fiery-smelt were 40): the line follows them.
        items.register(RuneItem.tool(
                "other_fiery",
                Rarity.RARE,
                ToolKind.PICKAXE,
                "fiery_pickaxe",
                ToolSpec.DEFAULT
                        .withTrait("fiery_pickaxe", 0)
                        .described("affinity", 10)
                        .described("smelt", 40)));
        List<Component> lore = items.create(items.get("other_fiery"), 1).getItemMeta().lore();
        int trait = indexOf(lore, "rune.item.lore.trait.fiery_pickaxe.0");
        TranslatableComponent desc = (TranslatableComponent) lore.get(trait + traitLineCount("fiery_pickaxe"));
        assertEquals(
                Component.text("40").color(NamedTextColor.WHITE),
                desc.arguments().get(1).asComponent());
    }

    @Test
    void obsidianShowsItsDrawbackAndBirchItsFelledTreeBoost() {
        assertTrue(text("obsidian_pickaxe", "en_us").contains("slower"));
        assertTrue(text("birch_axe", "en_us").contains("Speed I"));
        assertTrue(text("obsidian_pickaxe", "fr_fr").contains("lent"));
    }

    @Test
    void everyLanguageHasTheSameNumberOfLinesForADescription() {
        for (String language : LangFiles.LANGUAGES) {
            assertEquals(
                    LoreLines.find("rune.trait.fiery_pickaxe.desc").orElseThrow().count(),
                    LoreLines.find("rune.trait.fiery_pickaxe.desc").orElseThrow().parts().get(language).size());
        }
    }

    private String text(String trait, String language) {
        return String.join(
                " ",
                LoreLines.find("rune.trait." + trait + ".desc")
                        .orElseThrow()
                        .parts()
                        .get(language));
    }

    private static int traitLineCount(String trait) {
        return LoreLines.find("rune.item.lore.trait." + trait).orElseThrow().count();
    }

    private static int indexOf(List<Component> lore, String key) {
        for (int i = 0; i < lore.size(); i++) {
            if (lore.get(i) instanceof TranslatableComponent t && t.key().equals(key)) {
                return i;
            }
        }
        throw new AssertionError("No lore line " + key + " in " + lore);
    }
}
