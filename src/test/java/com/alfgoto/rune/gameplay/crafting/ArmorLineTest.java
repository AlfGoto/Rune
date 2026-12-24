package com.alfgoto.rune.gameplay.crafting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.registry.TestContent;
import com.alfgoto.rune.gameplay.items.ArmorKind;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

/** The ArmorLine builder, proved with the test line (ids {@code test_<rarity>_<piece>}). */
class ArmorLineTest {

    private RunePlugin plugin;
    private ItemRegistry items;
    private RecipeBook book;
    private ToolLoadout loadout;

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        items = plugin.context().get(ItemRegistry.class);
        book = plugin.context().get(RecipeBook.class);
        loadout = plugin.context().get(ToolLoadout.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private static String id(Rarity rarity, ArmorKind kind) {
        return ArmorLine.pieceId("test", rarity, kind);
    }

    @Test
    void theTwentyIdsExistWithTheRightRarityAndKind() {
        int count = 0;
        for (Rarity rarity : Rarity.normal()) {
            for (ArmorKind kind : ArmorKind.values()) {
                RuneItem item = items.get(id(rarity, kind));
                assertEquals(rarity, item.rarity());
                assertEquals(kind, item.armorSpec().orElseThrow().kind());
                assertTrue(TestContent.isTest(item.id()));
                count++;
            }
        }
        assertEquals(20, count);
    }

    @Test
    void eachPieceHasItsOwnTraitWorthTheConfigValueOfItsRarity() {
        for (Rarity rarity : Rarity.normal()) {
            RuneItem boots = items.get(id(rarity, ArmorKind.BOOTS));
            var spec = boots.armorSpec().orElseThrow();
            assertEquals("test_boots", spec.traitId().orElseThrow());
            assertEquals(1, spec.traitBindings().size());
            assertEquals("test_line_boots", spec.traitBindings().get(0).effectId());
            assertEquals(rarity.ordinal() + 1, spec.traitBindings().get(0).value());
        }
        // The Trait differs by piece: no set bonus (D7), nothing reads several pieces together.
        assertEquals(
                "test_helmet",
                items.get(id(Rarity.RARE, ArmorKind.HELMET)).armorSpec().orElseThrow().traitId().orElseThrow());
    }

    @Test
    void protectionComesFromTheRarityTable() {
        assertEquals(1, items.armorStats(items.get(id(Rarity.COMMON, ArmorKind.HELMET))).orElseThrow().defense());
        assertEquals(8, items.armorStats(items.get(id(Rarity.LEGENDARY, ArmorKind.CHESTPLATE))).orElseThrow().defense());
    }

    @Test
    void sixteenUpgradesAndFourStarterRecipes() {
        List<CraftingRecipe> recipes = new ArrayList<>();
        for (Rarity rarity : Rarity.normal()) {
            for (ArmorKind kind : ArmorKind.values()) {
                recipes.add(book.find(id(rarity, kind)).orElseThrow());
            }
        }
        assertEquals(20, recipes.size());
        long upgrades = recipes.stream().filter(r -> r.ingredients().containsKey('P')).count();
        assertEquals(16, upgrades);
        for (CraftingRecipe recipe : recipes) {
            RuneItem result = items.get(recipe.result());
            if (result.rarity() == Rarity.COMMON) {
                assertEquals(1, recipe.level(), "Common pieces are Starter Recipes");
                assertFalse(recipe.ingredients().containsKey('P'));
            } else {
                Rarity below = Rarity.normal().get(result.rarity().ordinal() - 1);
                ArmorKind kind = result.armorSpec().orElseThrow().kind();
                assertEquals(id(below, kind), recipe.ingredients().get('P').itemId());
                assertTrue(recipe.level() > 1);
            }
        }
    }

    @Test
    void anUpgradeKeepsTheRunesOfThePieceBelowAndExtraRunesGoBack() {
        RuneRegistry runes = plugin.context().get(RuneRegistry.class);
        Rune a = rune(runes, "line_a");
        Rune b = rune(runes, "line_b");
        ItemStack common = items.create(items.get(id(Rarity.COMMON, ArmorKind.HELMET)), 1);
        // Common helmet: 1 slot. Uncommon: 2 slots.
        assertEquals(ToolLoadout.Result.INSTALLED, loadout.install(common, a, 1));
        ItemStack uncommon = items.create(items.get(id(Rarity.UNCOMMON, ArmorKind.HELMET)), 1);
        List<ToolLoadout.Installed> overflow = loadout.inherit(uncommon, List.of(common));
        assertTrue(overflow.isEmpty());
        assertEquals(1, loadout.installed(uncommon).size());
        assertEquals("line_a", loadout.installed(uncommon).get(0).rune().id());

        // An Uncommon helmet with 2 Runes upgraded to... a Common one (1 slot): the extra Rune comes back.
        ItemStack full = items.create(items.get(id(Rarity.UNCOMMON, ArmorKind.HELMET)), 1);
        loadout.install(full, a, 1);
        loadout.install(full, b, 1);
        ItemStack small = items.create(items.get(id(Rarity.COMMON, ArmorKind.HELMET)), 1);
        List<ToolLoadout.Installed> back = loadout.inherit(small, List.of(full));
        assertEquals(1, back.size());
        assertEquals("line_b", back.get(0).rune().id());
    }

    @Test
    void aBrokenPieceGivesNothing_D44() {
        ActiveEffects effects = plugin.context().get(ActiveEffects.class);
        Player player = MockBukkit.getMock().addPlayer();
        ItemStack boots = items.create(items.get(id(Rarity.EPIC, ArmorKind.BOOTS)), 1);
        player.getInventory().setBoots(boots);
        assertEquals(4.0, effects.total(player, "test_line_boots"));
        assertEquals(4.0, effects.perPiece(player, "test_line_boots").get(EquipmentSlot.FEET));
        assertEquals(0.0, effects.perPiece(player, "test_line_boots").get(EquipmentSlot.HEAD));

        // Wear it to 0 durability: the Broken rule cancels the damage and the Trait goes away.
        BrokenToolListener listener = plugin.context().get(BrokenToolListener.class);
        ItemStack worn = player.getInventory().getBoots();
        var meta = (org.bukkit.inventory.meta.Damageable) worn.getItemMeta();
        meta.setDamage(meta.getMaxDamage() - 1);
        worn.setItemMeta(meta);
        listener.onItemDamage(new org.bukkit.event.player.PlayerItemDamageEvent(player, worn, 1));
        player.getInventory().setBoots(worn);
        assertTrue(listener.isBroken(worn));
        assertEquals(0.0, effects.total(player, "test_line_boots"));
    }

    @Test
    void theTestLineIsHiddenFromTheRecipeBook() {
        Player player = MockBukkit.getMock().addPlayer();
        book.sync(player);
        for (CraftingRecipe recipe : book.all()) {
            if (recipe.id().startsWith("test_")) {
                assertFalse(player.hasDiscoveredRecipe(book.key(recipe.id())), recipe.id());
            }
        }
    }

    private static Rune rune(RuneRegistry runes, String id) {
        return runes.register(new Rune(
                new RuneItem(id, Rarity.COMMON, org.bukkit.Material.PAPER, "test_rune"),
                com.alfgoto.rune.gameplay.effects.Effect.named(id).with(10, 10),
                java.util.Set.of(Fit.HELMET)));
    }
}
