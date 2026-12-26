package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.crafting.ArmorLine;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.items.ArmorKind;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.text.Rarity;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

/** The Gale line: 20 pieces, Agility unlock, Traits with real numbers, rare materials at Epic and Legendary. */
class GaleLineTest {

    private RunePlugin plugin;
    private ItemRegistry items;

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        items = plugin.context().get(ItemRegistry.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private static String id(Rarity rarity, ArmorKind kind) {
        return ArmorLine.pieceId("gale", rarity, kind);
    }

    @Test
    void twentyPiecesExist() {
        int count = 0;
        for (Rarity rarity : Rarity.normal()) {
            for (ArmorKind kind : ArmorKind.values()) {
                assertEquals(rarity, items.get(id(rarity, kind)).rarity());
                count++;
            }
        }
        assertEquals(20, count);
    }

    @Test
    void recipesAreUnlockedByAgilityAndUpgradeTheBelowPiece() {
        RecipeBook book = plugin.context().get(RecipeBook.class);
        for (ArmorKind kind : ArmorKind.values()) {
            CraftingRecipe common = book.find(id(Rarity.COMMON, kind)).orElseThrow();
            assertEquals("agility", common.job().id());
            assertEquals(1, common.level());
            CraftingRecipe rare = book.find(id(Rarity.RARE, kind)).orElseThrow();
            assertEquals("agility", rare.job().id());
            assertEquals(11, rare.level());
            assertEquals("agility", book.find(id(Rarity.UNCOMMON, kind)).orElseThrow().job().id());
            assertEquals(4, book.find(id(Rarity.UNCOMMON, kind)).orElseThrow().level());
            assertEquals(id(Rarity.UNCOMMON, kind), rare.ingredients().get('P').itemId());
        }
    }

    @Test
    void traitsReadTheirNumbers() {
        ActiveEffects effects = plugin.context().get(ActiveEffects.class);
        Player player = MockBukkit.getMock().addPlayer();
        player.getInventory().setBoots(items.create(items.get(id(Rarity.RARE, ArmorKind.BOOTS)), 1));
        player.getInventory().setChestplate(items.create(items.get(id(Rarity.RARE, ArmorKind.CHESTPLATE)), 1));
        assertEquals(35.0, effects.total(player, GaleEffects.BOOTS_JUMP));
        assertEquals(100.0, effects.total(player, GaleEffects.CHESTPLATE_FALL));
        assertEquals(0.0, effects.total(player, GaleEffects.HELMET_SPEED));
        assertEquals(0.0, effects.total(player, GaleEffects.LEGGINGS_SPEED));
    }

    @Test
    void epicAndLegendaryUseRareMaterials() {
        RecipeBook book = plugin.context().get(RecipeBook.class);
        for (ArmorKind kind : ArmorKind.values()) {
            CraftingRecipe epic = book.find(id(Rarity.EPIC, kind)).orElseThrow();
            assertEquals(id(Rarity.RARE, kind), epic.ingredients().get('P').itemId());
            assertEquals("golden_sapling", epic.ingredients().get('R').itemId());
            CraftingRecipe legendary = book.find(id(Rarity.LEGENDARY, kind)).orElseThrow();
            assertEquals(id(Rarity.EPIC, kind), legendary.ingredients().get('P').itemId());
            assertEquals("golden_log", legendary.ingredients().get('R').itemId());
            assertEquals("golden_wheat_seeds", legendary.ingredients().get('S').itemId());
            assertEquals("agility", epic.job().id());
            assertEquals("agility", legendary.job().id());
            assertEquals(17, epic.level());
            assertEquals(23, legendary.level());
        }
    }

    @Test
    void epicAndLegendaryTraitsAreStronger() {
        ActiveEffects effects = plugin.context().get(ActiveEffects.class);
        Player player = MockBukkit.getMock().addPlayer();
        player.getInventory().setBoots(items.create(items.get(id(Rarity.LEGENDARY, ArmorKind.BOOTS)), 1));
        player.getInventory().setLeggings(items.create(items.get(id(Rarity.EPIC, ArmorKind.LEGGINGS)), 1));
        assertEquals(70.0, effects.total(player, GaleEffects.BOOTS_JUMP));
        assertEquals(16.0, effects.total(player, GaleEffects.LEGGINGS_SPEED));
    }
}
