package com.alfgoto.rune.content.crafting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.blueprints.Blueprints;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.farming.Bounty;
import com.alfgoto.rune.gameplay.farming.BountyRules;
import com.alfgoto.rune.gameplay.items.ArmorKind;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class FarmingArmorTest {

    private static final List<String> COMMON =
            List.of("gardeners_cap", "gardeners_vest", "gardeners_trousers", "gardeners_boots");

    private ServerMock server;
    private ItemRegistry items;
    private RecipeBook book;
    private ToolLoadout loadout;
    private Bounty bounty;
    private Blueprints blueprints;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        items = plugin.context().get(ItemRegistry.class);
        book = plugin.context().get(RecipeBook.class);
        loadout = plugin.context().get(ToolLoadout.class);
        bounty = plugin.context().get(Bounty.class);
        blueprints = plugin.context().get(Blueprints.class);
        server.getScheduler().performOneTick(); // Rune recipes reach the server one tick later
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void fourCommonPiecesAreCraftableAtFarming3() {
        List<ArmorKind> kinds = List.of(ArmorKind.HELMET, ArmorKind.CHESTPLATE, ArmorKind.LEGGINGS, ArmorKind.BOOTS);
        for (int i = 0; i < 4; i++) {
            String id = COMMON.get(i);
            assertEquals(kinds.get(i), items.get(id).armorSpec().orElseThrow().kind(), id);
            assertEquals(Rarity.COMMON, items.get(id).rarity());
            assertEquals("rune:farming_common", items.get(id).armorSpec().orElseThrow().equipment());
            var recipe = book.find(id).orElseThrow();
            assertEquals(3, recipe.level());
            assertEquals("farming", recipe.job().id());
            assertNotNull(server.getRecipe(book.key(id)), id + " server recipe");
        }
    }

    @Test
    void fourUncommonPiecesUpgradeTheCommonPiecesAtFarming7() {
        List<String> uncommon =
                List.of("orchardists_hat", "orchardists_jerkin", "orchardists_leggings", "orchardists_boots");
        for (int i = 0; i < 4; i++) {
            String id = uncommon.get(i);
            assertEquals(Rarity.UNCOMMON, items.get(id).rarity());
            assertEquals("rune:farming_uncommon", items.get(id).armorSpec().orElseThrow().equipment());
            var recipe = book.find(id).orElseThrow();
            assertEquals(7, recipe.level());
            assertEquals("farming", recipe.job().id());
            assertNotNull(server.getRecipe(book.key(id)), id + " server recipe");
            var ids = recipe.ingredients().values().stream().map(ing -> ing.itemId()).toList();
            assertTrue(ids.contains(COMMON.get(i)), id + " consumes the Common piece");
            assertTrue(ids.contains("reinforced_lining"), id + " needs a Reinforced Lining");
        }
    }

    @Test
    void fourEpicPiecesUpgradeTheRarePiecesAtFarming18() {
        List<String> rare =
                List.of("agronomists_hood", "agronomists_cuirass", "agronomists_leggings", "agronomists_boots");
        List<String> epic = List.of("verdant_helm", "verdant_cuirass", "verdant_leggings", "verdant_boots");
        for (int i = 0; i < 4; i++) {
            String id = epic.get(i);
            assertEquals(Rarity.EPIC, items.get(id).rarity());
            assertEquals("rune:farming_epic", items.get(id).armorSpec().orElseThrow().equipment());
            var recipe = book.find(id).orElseThrow();
            assertEquals(18, recipe.level());
            assertEquals("farming", recipe.job().id());
            assertNotNull(server.getRecipe(book.key(id)), id + " server recipe");
            var ids = recipe.ingredients().values().stream().map(ing -> ing.itemId()).toList();
            assertTrue(ids.contains(rare.get(i)), id + " consumes the Rare piece");
            assertTrue(ids.contains("abyssal_plate"), id + " needs an Abyssal Plate");
        }
    }

    @Test
    void fourLegendaryPiecesNeedABlueprintAndUpgradeFromTheEpicPieces() {
        List<String> epic = List.of("verdant_helm", "verdant_cuirass", "verdant_leggings", "verdant_boots");
        List<String> legendary = List.of("crown_of_plenty", "mantle_of_the_harvest", "meadow_stride", "furrow_step");
        for (int i = 0; i < 4; i++) {
            String id = legendary.get(i);
            assertEquals(Rarity.LEGENDARY, items.get(id).rarity());
            assertEquals("rune:farming_legendary", items.get(id).armorSpec().orElseThrow().equipment());
            var recipe = book.find(id).orElseThrow();
            assertTrue(recipe.blueprint(), id + " is a Blueprint recipe");
            assertEquals("farming", recipe.job().id());
            var ids = recipe.ingredients().values().stream().map(ing -> ing.itemId()).toList();
            assertTrue(ids.contains(epic.get(i)), id + " consumes the Epic piece");
            assertTrue(ids.contains("legendary_core"), id + " needs a Legendary Core");
            assertTrue(blueprints.find(id).isPresent(), id + " Blueprint");
        }
    }

    @Test
    void fourRarePiecesUpgradeTheUncommonPiecesAtFarming12() {
        List<String> uncommon =
                List.of("orchardists_hat", "orchardists_jerkin", "orchardists_leggings", "orchardists_boots");
        List<String> rare =
                List.of("agronomists_hood", "agronomists_cuirass", "agronomists_leggings", "agronomists_boots");
        for (int i = 0; i < 4; i++) {
            String id = rare.get(i);
            assertEquals(Rarity.RARE, items.get(id).rarity());
            assertEquals("rune:farming_rare", items.get(id).armorSpec().orElseThrow().equipment());
            var recipe = book.find(id).orElseThrow();
            assertEquals(12, recipe.level());
            assertEquals("farming", recipe.job().id());
            assertNotNull(server.getRecipe(book.key(id)), id + " server recipe");
            var ids = recipe.ingredients().values().stream().map(ing -> ing.itemId()).toList();
            assertTrue(ids.contains(uncommon.get(i)), id + " consumes the Uncommon piece");
            assertTrue(ids.contains("gem_setting"), id + " needs a Gem Setting");
        }
    }

    @Test
    void oneChargePerCropTypeTheSameTypeOnlyRefreshesItsTimer() {
        AtomicLong now = new AtomicLong(1_000);
        Bounty b = new Bounty(10, 90_000, now::get);
        UUID id = UUID.randomUUID();
        assertEquals(1, b.harvest(id, Material.WHEAT));
        assertEquals(1, b.harvest(id, Material.WHEAT));
        assertEquals(2, b.harvest(id, Material.CARROTS));
        assertEquals(3, b.harvest(id, Material.POTATOES));
    }

    @Test
    void eachTypeLastsNinetySecondsFromItsLastHarvest() {
        AtomicLong now = new AtomicLong(1_000);
        Bounty b = new Bounty(10, 90_000, now::get);
        UUID id = UUID.randomUUID();
        b.harvest(id, Material.WHEAT);
        now.addAndGet(60_000);
        b.harvest(id, Material.CARROTS);
        now.addAndGet(30_000); // wheat is 90 s old, carrots 30 s
        assertEquals(1, b.charges(id));
        b.harvest(id, Material.CARROTS); // refresh
        now.addAndGet(89_999);
        assertEquals(1, b.charges(id));
        now.addAndGet(1);
        assertEquals(0, b.charges(id));
    }

    @Test
    void chargesStopAtTen() {
        Bounty b = new Bounty(10, 90_000, () -> 0L);
        UUID id = UUID.randomUUID();
        Material[] types = {
            Material.WHEAT, Material.CARROTS, Material.POTATOES, Material.BEETROOTS, Material.NETHER_WART,
            Material.COCOA, Material.PUMPKIN, Material.MELON, Material.SUGAR_CANE, Material.CACTUS,
            Material.BAMBOO, Material.KELP
        };
        for (Material type : types) {
            b.harvest(id, type);
        }
        assertEquals(10, b.charges(id));
        assertEquals(1.0, b.fraction(id), 1e-9);
    }

    @Test
    void traitsFollowTheChargesAndStackAcrossPieces() {
        Player player = server.addPlayer();
        player.getInventory().setHelmet(items.create(items.get("gardeners_cap"), 1));
        player.getInventory().setBoots(items.create(items.get("gardeners_boots"), 1));

        assertEquals(0, loadout.wornTotal(player, BountyRules.EXTRA_DROP), 1e-9, "no charge, no bonus");
        Material[] types = {Material.WHEAT, Material.CARROTS, Material.POTATOES, Material.BEETROOTS, Material.COCOA};
        for (Material type : types) {
            bounty.harvest(player.getUniqueId(), type);
        }
        assertEquals(5, loadout.wornTotal(player, BountyRules.EXTRA_DROP), 1e-9, "common 10% x 5/10");
        assertEquals(5, loadout.wornTotal(player, BountyRules.JUMP), 1e-9, "common 10% x 5/10");
        assertEquals(10, loadout.wornTotal(player, BountyRules.FALL_REDUCTION), 1e-9, "common 20% x 5/10");
        assertEquals(0, loadout.wornTotal(player, BountyRules.DAMAGE_REDUCTION), 1e-9, "no chestplate");
    }

    @Test
    void farmingQuestRewardsAreLegendaryQuestEntries() {
        var entries = com.alfgoto.rune.foundations.config.StructureLootConfig.defaults().entries();
        for (String id : List.of("harvest_moon", "verdant_heart", "meadow_stride")) {
            assertTrue(entries.stream().anyMatch(e -> e.id().equals(id)
                    && e.table().equals("rune:quests/farming")
                    && e.job().equals("farming")
                    && e.minLevel() == 25), id);
        }
    }
}
