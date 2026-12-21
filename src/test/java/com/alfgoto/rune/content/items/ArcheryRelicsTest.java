package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.config.StructureLootConfig;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.weapons.WeaponStats;
import com.alfgoto.rune.text.Rarity;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

/** Phoenix Bow and Ghast Wand, the Archery Relics (docs/jobs/combat-archery.md). */
class ArcheryRelicsTest {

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
    void bothAreLegendaryRelicsOfTheRightKind() {
        assertEquals(Rarity.LEGENDARY, items.get("phoenix_bow").rarity());
        assertEquals(Rarity.LEGENDARY, items.get("ghast_wand").rarity());
        assertEquals(ToolKind.BOW, items.toolStats(items.get("phoenix_bow")).orElseThrow().kind());
        assertEquals(ToolKind.WAND, items.toolStats(items.get("ghast_wand")).orElseThrow().kind());
    }

    @Test
    void phoenixBowHasTheBurstTrait() {
        assertEquals(1, total("phoenix_bow", PhoenixBurstListener.EFFECT_ID));
    }

    @Test
    void ghastWandIsARange100LaserWithAFireballEveryThirdShot() {
        assertEquals(100, total("ghast_wand", WandsModule.RANGE_EFFECT));
        assertEquals(3, total("ghast_wand", GhastFireballListener.EFFECT_ID));
    }

    @Test
    void everyThirdShotThrowsAFireball() {
        assertFalse(GhastFireballListener.isFireballShot(1, 3));
        assertFalse(GhastFireballListener.isFireballShot(2, 3));
        assertTrue(GhastFireballListener.isFireballShot(3, 3));
        assertTrue(GhastFireballListener.isFireballShot(6, 3));
        assertFalse(GhastFireballListener.isFireballShot(3, 0));
    }

    @Test
    void sunfireIsALegendaryWandWithBothTraits() {
        assertEquals(Rarity.LEGENDARY, items.get("sunfire").rarity());
        assertEquals(ToolKind.WAND, items.toolStats(items.get("sunfire")).orElseThrow().kind());
        assertEquals(100, total("sunfire", WandsModule.RANGE_EFFECT));
        assertEquals(1, total("sunfire", PhoenixBurstListener.EFFECT_ID));
        assertEquals(3, total("sunfire", GhastFireballListener.EFFECT_ID));
    }

    @Test
    void sunfireDoes10DamageAt1Point5ShotsPerSecond() {
        var stats = WeaponStats.of(
                items.toolStats(items.get("sunfire")).orElseThrow(),
                loadout.sources(items.create(items.get("sunfire"), 1)));
        assertEquals(10, stats.damage(), 1e-9);
        assertEquals(1.5, stats.attackSpeed(), 1e-9);
    }

    @Test
    void wandBurstIsOnTheClosestMobElseWhereTheBeamStops() {
        var world = MockBukkit.getMock().addSimpleWorld("sunfire");
        Location eye = new Location(world, 0, 0, 0);
        Location near = new Location(world, 5, 0, 0);
        Location far = new Location(world, 9, 0, 0);
        Location end = new Location(world, 100, 0, 0);
        assertEquals(near, PhoenixBurstListener.landing(eye, List.of(far, near), end));
        assertEquals(end, PhoenixBurstListener.landing(eye, List.of(), end));
    }

    @Test
    void sunfireRecipeFusesBothRelicsWithTwoCores() {
        var recipe = book.find("sunfire").orElseThrow();
        assertEquals("sunfire", recipe.result());
        assertEquals(25, recipe.level());
        assertEquals("archery", recipe.job().id());
        String cells = String.join("", recipe.shape());
        assertEquals(2, cells.chars().filter(c -> c == 'C').count());
        assertEquals(2, cells.chars().filter(c -> c == 'N').count());
        assertEquals(2, cells.chars().filter(c -> c == 'B').count());
        assertEquals(5, recipe.ingredients().size());
    }

    @Test
    void lootEntriesAreInBastionNetherFortressAndLegendaryArcheryQuests() {
        var entries = StructureLootConfig.defaults().entries();
        for (var entry : entries) {
            if (entry.id().equals("phoenix_bow") || entry.id().equals("ghast_wand")) {
                assertEquals("archery", entry.job());
                assertEquals(25, entry.minLevel());
            }
        }
        assertTrue(entries.stream().anyMatch(e -> e.id().equals("ghast_wand")
                && e.table().equals("minecraft:chests/nether_bridge") && e.chance() == 0.01));
        assertTrue(entries.stream().anyMatch(e -> e.id().equals("phoenix_bow")
                && e.table().equals("minecraft:chests/bastion_treasure") && e.chance() == 0.01));
        for (String item : new String[] {"phoenix_bow", "ghast_wand"}) {
            assertTrue(entries.stream().anyMatch(
                    e -> e.id().equals(item) && e.table().equals("rune:quests/archery") && e.chance() == 0.02));
        }
    }
}
