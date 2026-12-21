package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolStats;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.weapons.AttackSpeed;
import com.alfgoto.rune.gameplay.weapons.Infinity;
import com.alfgoto.rune.gameplay.weapons.WeaponDamage;
import com.alfgoto.rune.text.Rarity;
import java.util.Set;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/** Longbow, Repeater and Scoped Bow (docs/jobs/combat-archery.md, "Archery weapons"). */
class RareArcheryWeaponsTest {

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

    private Player holding(String id) {
        Player player = server.addPlayer();
        player.getInventory().setItemInMainHand(items.create(items.get(id), 1));
        effects.refresh(player);
        return player;
    }

    @Test
    void rarityKindAndStats() {
        for (String id : new String[] {"longbow", "repeater", "scoped_bow"}) {
            assertEquals(Rarity.RARE, items.get(id).rarity(), id);
        }
        assertEquals(ToolKind.BOW, stats("longbow").kind());
        assertEquals(ToolKind.CROSSBOW, stats("repeater").kind());
        assertEquals(ToolKind.BOW, stats("scoped_bow").kind());
        // Damage in the doc: Longbow 10 (8 x 1.25), Repeater 11, Scoped Bow 8.
        assertEquals(8.0, stats("longbow").damage(), 1e-9);
        assertEquals(11.0, stats("repeater").damage(), 1e-9);
        assertEquals(8.0, stats("scoped_bow").damage(), 1e-9);
    }

    @Test
    void longbowTraits() {
        Player player = holding("longbow");
        assertEquals(10.0, WeaponDamage.apply(8, effects.tool(player), Set.of()), 1e-9);
        assertEquals(50.0, Stacking.total(ArrowSpeedListener.EFFECT, effects.tool(player)), 1e-9);
        assertEquals(1.5, ArrowSpeedListener.multiplier(50), 1e-9);
        assertEquals(-15.0, Stacking.total(AttackSpeed.EFFECT, effects.tool(player)), 1e-9);
        assertEquals(0.85, AttackSpeed.multiplier(-15), 1e-9);
        assertEquals(0.55, Infinity.chance(effects.tool(player)), 1e-9);
    }

    @Test
    void repeaterLoadsThreeBolts() {
        Player player = holding("repeater");
        assertEquals(3.0, Stacking.total(RepeaterListener.EFFECT, effects.tool(player)), 1e-9);
    }

    @Test
    void scopedBowHasASixtyFourBlockScope() {
        Player player = holding("scoped_bow");
        assertEquals(64.0, Stacking.total(ScopeListener.EFFECT, effects.tool(player)), 1e-9);
    }

    @Test
    void recipesUnlockAtTheirArcheryLevels() {
        RecipeBook book = plugin.context().get(RecipeBook.class);
        assertLevel(book, "longbow", 11);
        assertLevel(book, "repeater", 13);
        assertLevel(book, "scoped_bow", 14);
    }

    private static void assertLevel(RecipeBook book, String id, int level) {
        CraftingRecipe recipe = book.find(id).orElseThrow();
        assertEquals("archery", recipe.job().id(), id);
        assertEquals(level, recipe.level(), id);
        assertEquals(id, recipe.result());
    }
}
