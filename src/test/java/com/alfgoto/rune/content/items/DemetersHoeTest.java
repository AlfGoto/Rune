package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.drops.ExtraJungleCropsListener;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.farming.CactusImmunityListener;
import com.alfgoto.rune.gameplay.farming.NetherFireResistanceListener;
import com.alfgoto.rune.gameplay.farming.UndergroundNightVisionListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.HeldTraits;
import com.alfgoto.rune.gameplay.runes.SpeedBonuses;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class DemetersHoeTest {

    private ServerMock server;
    private ItemRegistry items;
    private RecipeBook book;
    private ToolLoadout loadout;
    private SpeedBonuses speed;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        MockBukkit.getMock().getScheduler().performOneTick();
        items = plugin.context().get(ItemRegistry.class);
        book = plugin.context().get(RecipeBook.class);
        loadout = plugin.context().get(ToolLoadout.class);
        speed = plugin.context().get(SpeedBonuses.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void craftableFromTheFiveHoes() {
        assertEquals(Rarity.LEGENDARY, items.get("demeters_hoe").rarity());
        var recipe = book.find("demeters_hoe").orElseThrow();
        assertEquals("farming", recipe.job().id());
        assertEquals(18, recipe.level());
        assertNotNull(server.getRecipe(book.key("demeters_hoe")));
    }

    @Test
    void hasCapacityEighteenAndAllFiveExtrasAlwaysOn() {
        ItemStack hoe = items.create(items.get("demeters_hoe"), 1);
        assertEquals(18, loadout.capacity(hoe));
        var sources = loadout.sources(hoe);
        assertEquals(25, Stacking.total(BiomePickaxeTraits.AFFINITY_EVERYWHERE, sources));
        assertTrue(Stacking.total(ExtraJungleCropsListener.ID, sources) > 0);
        assertEquals(1, Stacking.total(CactusImmunityListener.CACTUS_IMMUNITY, sources));
        assertEquals(1, Stacking.total(NetherFireResistanceListener.NETHER_FIRE_RESISTANCE, sources));
        assertEquals(1, Stacking.total(HeldTraits.NO_WATER_PENALTY, sources));
        assertEquals(1, Stacking.total(UndergroundNightVisionListener.TRAIT, sources));
    }

    @Test
    void affinityGivesDropChanceEverywhereNotSpeed() {
        ItemStack hoe = items.create(items.get("demeters_hoe"), 1);
        var player = server.addPlayer();
        var block = player.getWorld().getBlockAt(0, 64, 0);
        assertEquals(25, speed.hoeDropPercent(hoe, player, block));
        assertEquals(0, speed.percent(hoe, player, block));
    }
}
