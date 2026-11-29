package com.alfgoto.rune.content.crafting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.blueprints.Blueprints;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.items.ArmorKind;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.woodcutting.Rhythm;
import com.alfgoto.rune.gameplay.woodcutting.RhythmRules;
import com.alfgoto.rune.text.Rarity;
import java.util.List;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class WoodcuttingArmorTest {

    private static final List<String> COMMON =
            List.of("lumberjacks_cap", "lumberjacks_vest", "lumberjacks_trousers", "lumberjacks_boots");
    private static final List<String> UNCOMMON =
            List.of("fellers_hood", "fellers_jerkin", "fellers_leggings", "fellers_boots");

    private ServerMock server;
    private ItemRegistry items;
    private RecipeBook book;
    private ToolLoadout loadout;
    private Rhythm rhythm;
    private Blueprints blueprints;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        items = plugin.context().get(ItemRegistry.class);
        book = plugin.context().get(RecipeBook.class);
        loadout = plugin.context().get(ToolLoadout.class);
        rhythm = plugin.context().get(Rhythm.class);
        blueprints = plugin.context().get(Blueprints.class);
        server.getScheduler().performOneTick(); // Rune recipes reach the server one tick later
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void eightPiecesAreCraftableWithRarityKindAndLevel() {
        List<ArmorKind> kinds = List.of(ArmorKind.HELMET, ArmorKind.CHESTPLATE, ArmorKind.LEGGINGS, ArmorKind.BOOTS);
        for (int i = 0; i < 4; i++) {
            for (String id : List.of(COMMON.get(i), UNCOMMON.get(i))) {
                RuneItem item = items.get(id);
                assertEquals(kinds.get(i), item.armorSpec().orElseThrow().kind(), id);
                assertNotNull(server.getRecipe(book.key(id)), id + " server recipe");
            }
            assertEquals(Rarity.COMMON, items.get(COMMON.get(i)).rarity());
            assertEquals(Rarity.UNCOMMON, items.get(UNCOMMON.get(i)).rarity());
            assertEquals(3, book.find(COMMON.get(i)).orElseThrow().level());
            assertEquals(7, book.find(UNCOMMON.get(i)).orElseThrow().level());
        }
    }

    @Test
    void everyUncommonPieceConsumesItsCommonPieceAndALining() {
        for (int i = 0; i < 4; i++) {
            CraftingRecipe recipe = book.find(UNCOMMON.get(i)).orElseThrow();
            String common = COMMON.get(i);
            assertTrue(recipe.ingredients().values().stream().anyMatch(ing -> common.equals(ing.itemId())));
            assertTrue(recipe.ingredients().values().stream()
                    .anyMatch(ing -> "reinforced_lining".equals(ing.itemId())));
        }
    }

    @Test
    void rareAndEpicPiecesUpgradeFromThePreviousPiece() {
        List<String> rare = List.of("sylvan_helm", "sylvan_cuirass", "sylvan_leggings", "sylvan_boots");
        List<String> epic = List.of("heartwood_helm", "heartwood_cuirass", "heartwood_leggings", "heartwood_boots");
        for (int i = 0; i < 4; i++) {
            assertEquals(Rarity.RARE, items.get(rare.get(i)).rarity());
            assertEquals(Rarity.EPIC, items.get(epic.get(i)).rarity());
            assertEquals(12, book.find(rare.get(i)).orElseThrow().level());
            assertEquals(18, book.find(epic.get(i)).orElseThrow().level());
            assertNotNull(server.getRecipe(book.key(rare.get(i))), rare.get(i));
            assertNotNull(server.getRecipe(book.key(epic.get(i))), epic.get(i));
            String previousRare = UNCOMMON.get(i);
            String previousEpic = rare.get(i);
            assertTrue(book.find(rare.get(i)).orElseThrow().ingredients().values().stream()
                    .anyMatch(ing -> previousRare.equals(ing.itemId())));
            assertTrue(book.find(epic.get(i)).orElseThrow().ingredients().values().stream()
                    .anyMatch(ing -> previousEpic.equals(ing.itemId())));
        }
        assertEquals("rune:woodcutting_rare", items.get("sylvan_helm").armorSpec().orElseThrow().equipment());
        assertEquals("rune:woodcutting_epic", items.get("heartwood_boots").armorSpec().orElseThrow().equipment());
    }

    @Test
    void legendaryPiecesNeedABlueprintAndUpgradeFromTheEpicPiece() {
        List<String> legendary = List.of("crown_of_the_grove", "elders_bark", "treetop_stride", "stags_hooves");
        List<String> epic = List.of("heartwood_helm", "heartwood_cuirass", "heartwood_leggings", "heartwood_boots");
        for (int i = 0; i < 4; i++) {
            String id = legendary.get(i);
            String previous = epic.get(i);
            assertEquals(Rarity.LEGENDARY, items.get(id).rarity());
            CraftingRecipe recipe = book.find(id).orElseThrow();
            assertTrue(recipe.blueprint(), id + " is a Blueprint recipe");
            assertTrue(recipe.ingredients().values().stream().anyMatch(ing -> previous.equals(ing.itemId())));
            assertTrue(recipe.ingredients().values().stream().anyMatch(ing -> "legendary_core".equals(ing.itemId())));
            assertTrue(blueprints.find(id).isPresent(), id + " Blueprint");
        }
        assertEquals("rune:woodcutting_legendary", items.get("stags_hooves").armorSpec().orElseThrow().equipment());
    }

    @Test
    void piecesWearTheWoodcuttingLayer() {
        assertEquals("rune:woodcutting_common", items.get("lumberjacks_cap").armorSpec().orElseThrow().equipment());
        assertEquals("rune:woodcutting_uncommon", items.get("fellers_boots").armorSpec().orElseThrow().equipment());
    }

    @Test
    void traitsFollowTheChargesAndStackAcrossPieces() {
        Player player = server.addPlayer();
        player.getInventory().setHelmet(items.create(items.get("fellers_hood"), 1));
        player.getInventory().setBoots(items.create(items.get("lumberjacks_boots"), 1));

        assertEquals(0, loadout.wornTotal(player, RhythmRules.CHOP_SPEED), 1e-9, "no charge, no bonus");
        for (int i = 0; i < 5; i++) {
            rhythm.add(player.getUniqueId());
        }
        assertEquals(12.5, loadout.wornTotal(player, RhythmRules.CHOP_SPEED), 1e-9, "uncommon 25% x 5/10");
        assertEquals(5, loadout.wornTotal(player, RhythmRules.JUMP), 1e-9, "common 10% x 5/10");
        assertEquals(10, loadout.wornTotal(player, RhythmRules.FALL_REDUCTION), 1e-9, "common 20% x 5/10");
        for (int i = 0; i < 10; i++) {
            rhythm.add(player.getUniqueId());
        }
        assertEquals(25, loadout.wornTotal(player, RhythmRules.CHOP_SPEED), 1e-9, "full charges");
        assertEquals(0, loadout.wornTotal(player, RhythmRules.DAMAGE_REDUCTION), 1e-9, "no chestplate");
    }
}
