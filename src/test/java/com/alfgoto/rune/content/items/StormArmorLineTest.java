package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.crafting.ArmorLine;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.items.ArmorKind;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.text.Rarity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

/** The Storm line: all 5 Rarities (20 pieces), Traits worth the config numbers, rare materials at the top. */
class StormArmorLineTest {

    private RunePlugin plugin;

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void twentyPiecesExist() {
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        for (Rarity rarity : Rarity.normal()) {
            for (ArmorKind kind : ArmorKind.values()) {
                assertEquals(rarity, items.get(ArmorLine.pieceId("storm", rarity, kind)).rarity());
            }
        }
    }

    @Test
    void traitsCarryTheConfigNumbers() {
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        var helmet = items.get(ArmorLine.pieceId("storm", Rarity.RARE, ArmorKind.HELMET))
                .armorSpec()
                .orElseThrow();
        assertEquals(StormArmorLineModule.STRIKE, helmet.traitBindings().get(0).effectId());
        assertEquals(10, helmet.traitBindings().get(0).value());
        var chest = items.get(ArmorLine.pieceId("storm", Rarity.COMMON, ArmorKind.CHESTPLATE))
                .armorSpec()
                .orElseThrow();
        assertEquals(StormArmorLineModule.MIGHT, chest.traitBindings().get(0).effectId());
        assertEquals(6, chest.traitBindings().get(0).value());
    }

    @Test
    void commonRecipeIsAStarterAndUpgradesNeedThePieceBelow() {
        RecipeBook book = plugin.context().get(RecipeBook.class);
        var common = book.find(ArmorLine.pieceId("storm", Rarity.COMMON, ArmorKind.BOOTS)).orElseThrow();
        assertEquals(1, common.level());
        var rare = book.find(ArmorLine.pieceId("storm", Rarity.RARE, ArmorKind.BOOTS)).orElseThrow();
        assertEquals(11, rare.level());
        assertTrue(rare.ingredients().values().stream()
                .anyMatch(i -> i.isRune() && i.itemId().equals("storm_uncommon_boots")));
    }

    @Test
    void everyRecipeIsUnlockedByCombatAtTheRightLevel() {
        RecipeBook book = plugin.context().get(RecipeBook.class);
        int[] levels = {1, 4, 11, 18, 25};
        for (ArmorKind kind : ArmorKind.values()) {
            int i = 0;
            for (Rarity rarity : Rarity.normal()) {
                var recipe = book.find(ArmorLine.pieceId("storm", rarity, kind)).orElseThrow();
                assertEquals("combat", recipe.job().id());
                assertEquals(levels[i++], recipe.level());
            }
        }
    }

    @Test
    void epicAndLegendaryUseTheRareMaterialsAndUpgradeTheRarePiece() {
        RecipeBook book = plugin.context().get(RecipeBook.class);
        var epic = book.find(ArmorLine.pieceId("storm", Rarity.EPIC, ArmorKind.CHESTPLATE)).orElseThrow();
        assertEquals(18, epic.level());
        assertTrue(epic.ingredients().values().stream()
                .anyMatch(i -> i.isRune() && i.itemId().equals("storm_rare_chestplate")));
        assertTrue(epic.ingredients().values().stream()
                .anyMatch(i -> i.isRune() && i.itemId().equals("tungsten_ingot")));
        var legendary = book.find(ArmorLine.pieceId("storm", Rarity.LEGENDARY, ArmorKind.HELMET)).orElseThrow();
        assertEquals(25, legendary.level());
        assertTrue(legendary.ingredients().values().stream()
                .anyMatch(i -> i.isRune() && i.itemId().equals("storm_epic_helmet")));
        assertTrue(legendary.ingredients().values().stream()
                .anyMatch(i -> i.isRune() && i.itemId().equals("golden_log")));
    }
}
