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

/** Hunter's Bow, Recurve Bow and Iron Crossbow (docs/jobs/combat-archery.md, "Archery weapons"). */
class ArcheryWeaponsTest {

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
    void rarityAndKind() {
        assertEquals(Rarity.COMMON, items.get("hunters_bow").rarity());
        assertEquals(Rarity.UNCOMMON, items.get("recurve_bow").rarity());
        assertEquals(Rarity.UNCOMMON, items.get("iron_crossbow").rarity());
        assertEquals(ToolKind.BOW, stats("hunters_bow").kind());
        assertEquals(ToolKind.BOW, stats("recurve_bow").kind());
        assertEquals(ToolKind.CROSSBOW, stats("iron_crossbow").kind());
        assertEquals(500, stats("iron_crossbow").durability());
    }

    @Test
    void huntersBowAddsTenPercentDamageAndKeepsTheArrowQuarterOfTheTime() {
        Player player = holding("hunters_bow");
        assertEquals(11.0, WeaponDamage.apply(10, effects.tool(player), Set.of()), 1e-9);
        assertEquals(25.0, Stacking.total(Infinity.EFFECT, effects.tool(player)), 1e-9);
        assertEquals(0.25, Infinity.chance(effects.tool(player)), 1e-9);
    }

    @Test
    void recurveBowAddsAttackSpeedAndFortyPercentInfinity() {
        Player player = holding("recurve_bow");
        assertEquals(15.0, Stacking.total(AttackSpeed.EFFECT, effects.tool(player)), 1e-9);
        assertEquals(0.40, Infinity.chance(effects.tool(player)), 1e-9);
        assertEquals(10.0, WeaponDamage.apply(10, effects.tool(player), Set.of()), 1e-9);
    }

    @Test
    void ironCrossbowHasNoCombatTrait() {
        Player player = holding("iron_crossbow");
        assertEquals(0.0, Infinity.chance(effects.tool(player)), 1e-9);
        assertEquals(10.0, WeaponDamage.apply(10, effects.tool(player), Set.of()), 1e-9);
    }

    @Test
    void recipesUnlockAtTheirArcheryLevels() {
        RecipeBook book = plugin.context().get(RecipeBook.class);
        assertLevel(book, "hunters_bow", 2);
        assertLevel(book, "recurve_bow", 5);
        assertLevel(book, "iron_crossbow", 6);
    }

    private static void assertLevel(RecipeBook book, String id, int level) {
        CraftingRecipe recipe = book.find(id).orElseThrow();
        assertEquals("archery", recipe.job().id(), id);
        assertEquals(level, recipe.level(), id);
        assertEquals(id, recipe.result());
    }
}
