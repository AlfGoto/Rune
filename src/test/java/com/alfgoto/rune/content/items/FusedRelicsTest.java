package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.drops.MagnetListener;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.HeldTraits;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.woodcutting.RelicTraits;
import com.alfgoto.rune.text.Rarity;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

/** Worldfeller and Grovewarden, the Woodcutting Fused Relics (docs/jobs/woodcutting.md, #97). */
class FusedRelicsTest {

    private ItemRegistry items;
    private ToolLoadout loadout;
    private RecipeBook book;

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        items = plugin.context().get(ItemRegistry.class);
        loadout = plugin.context().get(ToolLoadout.class);
        book = plugin.context().get(RecipeBook.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private double total(String id, String effect) {
        ItemStack tool = items.create(items.get(id), 1);
        return Stacking.total(effect, loadout.sources(tool));
    }

    @Test
    void bothAreLegendaryWithCapacity18() {
        for (String id : new String[] {"worldfeller", "grovewarden"}) {
            assertEquals(Rarity.LEGENDARY, items.get(id).rarity());
            assertEquals(18, loadout.capacity(items.create(items.get(id), 1)));
        }
    }

    @Test
    void worldfellerHasTheWaveAndTheMagnet() {
        assertEquals(1, total("worldfeller", RelicTraits.FANG_WAVE));
        assertTrue(total("worldfeller", MagnetListener.ID) > 0);
    }

    @Test
    void grovewardenKeepsTheTraitsOfItsTwoRelicsAndGuardsForests() {
        assertEquals(1, total("grovewarden", RelicTraits.FOREST_GUARD));
        assertEquals(1, total("grovewarden", RelicTraits.FREEZE_GAZERS));
        assertEquals(1, total("grovewarden", RelicTraits.REGROW));
    }

    @Test
    void riftHasTheSphereTheSpeedAndTheTunnel() {
        assertEquals(Rarity.LEGENDARY, items.get("rift").rarity());
        assertEquals(2, total("rift", SphereDigListener.EFFECT_ID));
        assertEquals(1, total("rift", SandwormListener.RIFT_ID));
        assertEquals(0, total("rift", SandwormListener.EFFECT_ID));
        assertTrue(total("rift", HeldTraits.NO_WATER_PENALTY) > 0);
    }

    @Test
    void riftIsCraftedFromSandwormAndTidecarverAtLevel25() {
        CraftingRecipe rift = book.find("rift").orElseThrow();
        assertEquals(25, rift.level());
        assertEquals(7, rift.ingredients().size());
        assertTrue(String.join("", rift.shape()).contains("S"));
        assertTrue(String.join("", rift.shape()).contains("T"));
    }

    @Test
    void theRecipesConsumeTheirRelicsAndNeedLevel25() {
        CraftingRecipe worldfeller = book.find("worldfeller").orElseThrow();
        CraftingRecipe grovewarden = book.find("grovewarden").orElseThrow();
        assertEquals(25, worldfeller.level());
        assertEquals(25, grovewarden.level());
        assertTrue(String.join("", worldfeller.shape()).contains("T"));
        assertEquals(7, worldfeller.ingredients().size());
        assertEquals(7, grovewarden.ingredients().size());
    }
}
