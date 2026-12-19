package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.crafting.ArmorLine;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.items.ArmorKind;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.text.Rarity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

/** The Verdant line: 12 pieces (Common to Rare), their Traits and the Upgrade chain. */
class VerdantArmorTest {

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
        return ArmorLine.pieceId("verdant", rarity, kind);
    }

    @Test
    void twelvePiecesExistAndEpicDoesNotYet() {
        for (Rarity rarity : new Rarity[] {Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE}) {
            for (ArmorKind kind : ArmorKind.values()) {
                RuneItem item = items.get(id(rarity, kind));
                assertEquals(rarity, item.rarity());
            }
        }
        assertFalse(items.find(id(Rarity.EPIC, ArmorKind.HELMET)).isPresent());
    }

    @Test
    void traitsGetStrongerWithRarity() {
        ActiveEffects effects = plugin.context().get(ActiveEffects.class);
        Player player = MockBukkit.getMock().addPlayer();
        double previous = 0;
        for (Rarity rarity : new Rarity[] {Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE}) {
            player.getInventory()
                    .setChestplate(items.create(items.get(id(rarity, ArmorKind.CHESTPLATE)), 1));
            double value = effects.total(player, VerdantListener.REGEN);
            assertTrue(value > previous, "Regeneration grows with Rarity");
            previous = value;
        }
    }

    @Test
    void eachPieceHasItsOwnTrait() {
        ActiveEffects effects = plugin.context().get(ActiveEffects.class);
        Player player = MockBukkit.getMock().addPlayer();
        ItemStack helmet = items.create(items.get(id(Rarity.RARE, ArmorKind.HELMET)), 1);
        ItemStack leggings = items.create(items.get(id(Rarity.RARE, ArmorKind.LEGGINGS)), 1);
        ItemStack boots = items.create(items.get(id(Rarity.RARE, ArmorKind.BOOTS)), 1);
        player.getInventory().setHelmet(helmet);
        player.getInventory().setLeggings(leggings);
        player.getInventory().setBoots(boots);
        assertEquals(3.0, effects.total(player, VerdantListener.FOOD_HEAL));
        assertEquals(30.0, effects.total(player, VerdantListener.HUNGER_SAVE));
        assertEquals(3.0, effects.total(player, VerdantListener.FOOD_SATURATION));
        assertEquals(0.0, effects.total(player, VerdantListener.REGEN));
    }

    @Test
    void recipesAreAnUpgradeChainUnlockedByExcavation() {
        RecipeBook book = plugin.context().get(RecipeBook.class);
        CraftingRecipe common = book.find(id(Rarity.COMMON, ArmorKind.HELMET)).orElseThrow();
        CraftingRecipe rare = book.find(id(Rarity.RARE, ArmorKind.BOOTS)).orElseThrow();
        assertEquals("excavation", common.job().id());
        assertEquals(1, common.level());
        assertEquals(11, rare.level());
        assertNotNull(rare.ingredients().get('P'));
        assertFalse(book.find(id(Rarity.EPIC, ArmorKind.BOOTS)).isPresent());
    }
}
