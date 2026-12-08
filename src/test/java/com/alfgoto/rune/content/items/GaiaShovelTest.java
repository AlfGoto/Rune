package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.excavation.FrostWalkerListener;
import com.alfgoto.rune.gameplay.excavation.PoisonImmunityListener;
import com.alfgoto.rune.gameplay.excavation.SoulStrideTask;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.HeldTraits;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class GaiaShovelTest {

    private ServerMock server;
    private ItemRegistry items;
    private RecipeBook book;
    private ToolLoadout loadout;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        MockBukkit.getMock().getScheduler().performOneTick();
        items = plugin.context().get(ItemRegistry.class);
        book = plugin.context().get(RecipeBook.class);
        loadout = plugin.context().get(ToolLoadout.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void craftableFromTheFiveShovels() {
        assertEquals(Rarity.LEGENDARY, items.get("gaia_shovel").rarity());
        assertEquals("excavation", book.find("gaia_shovel").orElseThrow().job().id());
        assertNotNull(server.getRecipe(book.key("gaia_shovel")));
    }

    @Test
    void hasAffinityEverywhereAndEveryExtraWithCapacityEighteen() {
        ItemStack shovel = items.create(items.get("gaia_shovel"), 1);
        var sources = loadout.sources(shovel);
        assertEquals(18, loadout.capacity(shovel));
        assertEquals(25, Stacking.total("trait_affinity_everywhere", sources));
        assertEquals(1, Stacking.total(HeldTraits.WATER_STRIDE, sources));
        assertEquals(1, Stacking.total(PoisonImmunityListener.POISON_IMMUNITY, sources));
        assertEquals(1, Stacking.total(FulguriteShovelModule.LIGHTNING_IMMUNITY, sources));
        assertTrue(Stacking.total(FulguriteShovelModule.THUNDER_SPEED, sources) > 0);
        assertEquals(2, Stacking.total(FrostWalkerListener.FROST_WALKER, sources));
        assertEquals(1, Stacking.total(SoulStrideTask.SOUL_STRIDE, sources));
    }
}
