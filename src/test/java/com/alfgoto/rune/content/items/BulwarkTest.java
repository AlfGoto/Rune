package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.content.runes.ThornsModule;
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

/** The Bulwark line, Common to Rare: 12 pieces, their Traits and recipes. */
class BulwarkTest {

    private RunePlugin plugin;
    private ItemRegistry items;
    private RecipeBook book;

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        items = plugin.context().get(ItemRegistry.class);
        book = plugin.context().get(RecipeBook.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private static String id(Rarity rarity, ArmorKind kind) {
        return ArmorLine.pieceId("bulwark", rarity, kind);
    }

    @Test
    void twentyPieces() {
        int count = 0;
        for (Rarity rarity : Rarity.normal()) {
            for (ArmorKind kind : ArmorKind.values()) {
                assertEquals(rarity, items.get(id(rarity, kind)).rarity());
                assertTrue(book.find(id(rarity, kind)).isPresent());
                count++;
            }
        }
        assertEquals(20, count);
    }

    @Test
    void epicAndLegendaryUseRareMaterialsAndUpgradeThePieceBelow() {
        for (ArmorKind kind : ArmorKind.values()) {
            CraftingRecipe epic = book.find(id(Rarity.EPIC, kind)).orElseThrow();
            assertEquals("tungsten_ingot", epic.ingredients().get('M').itemId());
            assertEquals(id(Rarity.RARE, kind), epic.ingredients().get('P').itemId());
            CraftingRecipe legendary = book.find(id(Rarity.LEGENDARY, kind)).orElseThrow();
            assertEquals("crystallized_soul", legendary.ingredients().get('M').itemId());
            assertEquals(id(Rarity.EPIC, kind), legendary.ingredients().get('P').itemId());
        }
    }

    @Test
    void commonIsAStarterRecipeAndUpgradesNeedMining() {
        for (ArmorKind kind : ArmorKind.values()) {
            CraftingRecipe common = book.find(id(Rarity.COMMON, kind)).orElseThrow();
            assertEquals(1, common.level());
            CraftingRecipe rare = book.find(id(Rarity.RARE, kind)).orElseThrow();
            assertEquals(10, rare.level());
            assertEquals(id(Rarity.UNCOMMON, kind), rare.ingredients().get('P').itemId());
        }
    }

    @Test
    void theTraitsWorkAndTheBootsGiveKnockbackResistance() {
        ActiveEffects effects = plugin.context().get(ActiveEffects.class);
        Player player = MockBukkit.getMock().addPlayer();
        player.getInventory().setBoots(items.create(items.get(id(Rarity.RARE, ArmorKind.BOOTS)), 1));
        player.getInventory().setLeggings(items.create(items.get(id(Rarity.UNCOMMON, ArmorKind.LEGGINGS)), 1));
        assertEquals(30.0, effects.total(player, BulwarkModule.KNOCKBACK));
        assertEquals(2.0, effects.total(player, ThornsModule.ID));
        player.getInventory().setBoots(items.create(items.get(id(Rarity.LEGENDARY, ArmorKind.BOOTS)), 1));
        assertEquals(50.0, effects.total(player, BulwarkModule.KNOCKBACK));
    }
}
