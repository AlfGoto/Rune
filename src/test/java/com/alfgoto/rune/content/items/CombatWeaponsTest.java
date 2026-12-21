package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolStats;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.weapons.WeaponDamage;
import com.alfgoto.rune.text.Rarity;
import java.util.Set;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/** Flint Sword, Bone Sword and Flint Knife (docs/jobs/combat-archery.md, "Combat weapons"). */
class CombatWeaponsTest {

    private ServerMock server;
    private RunePlugin plugin;
    private ItemRegistry items;
    private ActiveEffects effects;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        items = plugin.context().get(ItemRegistry.class);
        effects = plugin.context().get(ActiveEffects.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private ToolStats stats(String id) {
        return items.toolStats(items.get(id)).orElseThrow();
    }

    private double damageAgainst(String weapon, Set<String> typed) {
        Player player = server.addPlayer();
        player.getInventory().setItemInMainHand(items.create(items.get(weapon), 1));
        effects.refresh(player);
        var sources = effects.tool(player);
        return WeaponDamage.applyAgainst(WeaponDamage.apply(10, sources), sources, typed);
    }

    @Test
    void theThreeWeaponsAreCommonWithTheDocumentedStats() {
        for (String id : new String[] {"flint_sword", "bone_sword", "flint_knife"}) {
            assertEquals(Rarity.COMMON, items.get(id).rarity(), id);
        }
        assertEquals(ToolKind.SWORD, stats("flint_sword").kind());
        assertEquals(5.0, stats("flint_sword").damage());
        assertEquals(1.6, stats("flint_sword").attackSpeed());
        assertEquals(100, stats("flint_sword").durability());
        assertEquals(5.0, stats("bone_sword").damage());
        assertEquals(131, stats("bone_sword").durability());
        assertEquals(ToolKind.DAGGER, stats("flint_knife").kind());
        assertEquals(2.25, stats("flint_knife").damage(), 1e-9);
        assertEquals(3.2, stats("flint_knife").attackSpeed());
    }

    @Test
    void flintSwordDoesTenPercentMoreDamageEverywhere() {
        assertEquals(11.0, damageAgainst("flint_sword", Set.of()), 1e-9);
        assertEquals(11.0, damageAgainst("flint_sword", Set.of(WeaponDamage.SMITE)), 1e-9);
    }

    @Test
    void boneSwordDoesTwentyPercentMoreDamageToUndeadOnly() {
        assertEquals(12.0, damageAgainst("bone_sword", Set.of(WeaponDamage.SMITE)), 1e-9);
        assertEquals(10.0, damageAgainst("bone_sword", Set.of()), 1e-9);
    }

    @Test
    void flintKnifeHasNoTrait() {
        assertEquals(10.0, damageAgainst("flint_knife", Set.of(WeaponDamage.SMITE)), 1e-9);
    }

    @Test
    void ironboundSwordAndFangDaggerAreUncommonWithTheDocumentedStats() {
        assertEquals(Rarity.UNCOMMON, items.get("ironbound_sword").rarity());
        assertEquals(ToolKind.SWORD, stats("ironbound_sword").kind());
        assertEquals(500, stats("ironbound_sword").durability());
        assertEquals(Rarity.UNCOMMON, items.get("fang_dagger").rarity());
        assertEquals(ToolKind.DAGGER, stats("fang_dagger").kind());
        assertEquals(10.0, damageAgainst("ironbound_sword", Set.of()), 1e-9);
    }

    @Test
    void fangDaggerGivesItsWitherChance() {
        Player player = server.addPlayer();
        player.getInventory().setItemInMainHand(items.create(items.get("fang_dagger"), 1));
        effects.refresh(player);
        assertEquals(15.0, Stacking.total(FangListener.FANG_CHANCE, effects.tool(player)), 1e-9);
    }

    @Test
    void recipesUnlockAtTheirCombatLevels() {
        RecipeBook book = plugin.context().get(RecipeBook.class);
        assertLevel(book, "flint_sword", 2);
        assertLevel(book, "bone_sword", 3);
        assertLevel(book, "flint_knife", 2);
        assertLevel(book, "ironbound_sword", 5);
        assertLevel(book, "fang_dagger", 7);
    }

    private static void assertLevel(RecipeBook book, String id, int level) {
        CraftingRecipe recipe = book.find(id).orElseThrow();
        assertEquals("combat", recipe.job().id(), id);
        assertEquals(level, recipe.level(), id);
        assertTrue(recipe.result().equals(id), id);
    }
}
