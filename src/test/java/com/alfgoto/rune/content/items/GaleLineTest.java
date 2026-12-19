package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

/** The Gale line: 12 pieces (Common to Rare), Farming unlock, Traits with real numbers. */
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
    void twelvePiecesExist() {
        int count = 0;
        for (Rarity rarity : new Rarity[] {Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE}) {
            for (ArmorKind kind : ArmorKind.values()) {
                assertEquals(rarity, items.get(id(rarity, kind)).rarity());
                count++;
            }
        }
        assertEquals(12, count);
    }

    @Test
    void recipesAreUnlockedByFarmingAndUpgradeTheBelowPiece() {
        RecipeBook book = plugin.context().get(RecipeBook.class);
        for (ArmorKind kind : ArmorKind.values()) {
            CraftingRecipe common = book.find(id(Rarity.COMMON, kind)).orElseThrow();
            assertEquals("farming", common.job().id());
            assertEquals(1, common.level());
            CraftingRecipe rare = book.find(id(Rarity.RARE, kind)).orElseThrow();
            assertEquals(11, rare.level());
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
        assertTrue(effects.total(player, GaleEffects.LEGGINGS_SPEED) == 0.0);
    }
}
