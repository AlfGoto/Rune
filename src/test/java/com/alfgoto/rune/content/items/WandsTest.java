package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolStats;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/** The four wands: damage, Attack Speed and range by Rarity, bow-like Fit, laser colour, recipes. */
class WandsTest {

    private static final List<String> IDS = List.of("apprentice_wand", "adept_wand", "arcane_wand", "archmage_wand");
    private static final List<Rarity> RARITIES = List.of(Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE, Rarity.EPIC);
    private static final double[] DAMAGE = {4, 5, 6, 7};
    private static final double[] SPEED = {1.0, 1.25, 1.5, 1.75};
    private static final double[] RANGE = {15, 30, 60, 100};
    private static final int[] LEVEL = {4, 8, 12, 18};

    private ServerMock server;
    private RunePlugin plugin;
    private ItemRegistry items;
    private ToolLoadout loadout;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        items = plugin.context().get(ItemRegistry.class);
        loadout = plugin.context().get(ToolLoadout.class);
        server.getScheduler().performOneTick();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void numbersFollowTheRarity() {
        for (int i = 0; i < IDS.size(); i++) {
            var item = items.get(IDS.get(i));
            assertEquals(RARITIES.get(i), item.rarity());
            ToolStats stats = items.toolStats(item).orElseThrow();
            assertEquals(ToolKind.WAND, stats.kind());
            assertEquals(DAMAGE[i], stats.damage(), 1e-9);
            assertEquals(SPEED[i], stats.attackSpeed(), 1e-9);
            var sources = loadout.sources(items.create(item, 1));
            assertEquals(RANGE[i], Stacking.total(WandsModule.RANGE_EFFECT, sources), 1e-9);
        }
    }

    @Test
    void wandsTakeBowLikeRunes() {
        assertTrue(ToolLoadout.fitsOf(ToolKind.WAND).contains(Fit.BOW_LIKE));
        assertTrue(ToolKind.WAND.isBowLike());
    }

    @Test
    void eachWandHasItsRarityColourLook() {
        assertEquals("wand_laser_rare", WandsModule.lookId(Rarity.RARE));
    }

    @Test
    void recipesNeedArcheryLevels() {
        RecipeBook book = plugin.context().get(RecipeBook.class);
        for (int i = 0; i < IDS.size(); i++) {
            assertEquals(LEVEL[i], book.find(IDS.get(i)).orElseThrow().level());
            assertEquals("archery", book.find(IDS.get(i)).orElseThrow().job().id());
            assertNotNull(server.getRecipe(book.key(IDS.get(i))));
        }
    }
}
