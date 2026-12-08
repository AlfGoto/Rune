package com.alfgoto.rune.content.crafting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.blueprints.Blueprints;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.finds.Trove;
import com.alfgoto.rune.gameplay.finds.TroveRules;
import com.alfgoto.rune.gameplay.items.ArmorKind;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class ExcavationArmorTest {

    private static final List<String> COMMON = List.of("diggers_cap", "diggers_vest", "diggers_trousers", "diggers_boots");

    private ServerMock server;
    private ItemRegistry items;
    private RecipeBook book;
    private ToolLoadout loadout;
    private Trove trove;
    private Blueprints blueprints;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        items = plugin.context().get(ItemRegistry.class);
        book = plugin.context().get(RecipeBook.class);
        loadout = plugin.context().get(ToolLoadout.class);
        trove = plugin.context().get(Trove.class);
        blueprints = plugin.context().get(Blueprints.class);
        server.getScheduler().performOneTick(); // Rune recipes reach the server one tick later
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void fourCommonPiecesAreCraftableAtExcavation3WithoutAFind() {
        List<ArmorKind> kinds = List.of(ArmorKind.HELMET, ArmorKind.CHESTPLATE, ArmorKind.LEGGINGS, ArmorKind.BOOTS);
        for (int i = 0; i < 4; i++) {
            String id = COMMON.get(i);
            assertEquals(kinds.get(i), items.get(id).armorSpec().orElseThrow().kind(), id);
            assertEquals(Rarity.COMMON, items.get(id).rarity());
            assertEquals("rune:excavation_common", items.get(id).armorSpec().orElseThrow().equipment());
            var recipe = book.find(id).orElseThrow();
            assertEquals(3, recipe.level());
            assertEquals("excavation", recipe.job().id());
            assertNotNull(server.getRecipe(book.key(id)), id + " server recipe");
            assertTrue(recipe.ingredients().values().stream().noneMatch(ing -> "find".equals(ing.itemId())));
        }
    }

    @Test
    void fourUncommonPiecesUpgradeTheCommonPiecesAtExcavation7() {
        List<String> uncommon = List.of("delvers_hood", "delvers_jerkin", "delvers_leggings", "delvers_boots");
        List<String> finds = List.of("ancient_bone", "truffle", "raw_nugget", "seashell");
        for (int i = 0; i < 4; i++) {
            String id = uncommon.get(i);
            assertEquals(Rarity.UNCOMMON, items.get(id).rarity());
            assertEquals("rune:excavation_uncommon", items.get(id).armorSpec().orElseThrow().equipment());
            var recipe = book.find(id).orElseThrow();
            assertEquals(7, recipe.level());
            assertEquals("excavation", recipe.job().id());
            assertNotNull(server.getRecipe(book.key(id)), id + " server recipe");
            var ids = recipe.ingredients().values().stream().map(ing -> ing.itemId()).toList();
            assertTrue(ids.contains(COMMON.get(i)), id + " consumes the Common piece");
            assertTrue(ids.contains(finds.get(i)), id + " needs its Find");
            assertTrue(ids.contains("reinforced_lining"), id + " needs a Reinforced Lining");
        }
    }

    @Test
    void fourRarePiecesUpgradeTheUncommonPiecesAtExcavation12() {
        List<String> rare = List.of("geologists_helm", "geologists_cuirass", "geologists_leggings", "geologists_boots");
        List<String> uncommon = List.of("delvers_hood", "delvers_jerkin", "delvers_leggings", "delvers_boots");
        List<String> finds = List.of("amber", "fulgurite", "frost_crystal", "fossil");
        for (int i = 0; i < 4; i++) {
            String id = rare.get(i);
            assertEquals(Rarity.RARE, items.get(id).rarity());
            assertEquals("rune:excavation_rare", items.get(id).armorSpec().orElseThrow().equipment());
            var recipe = book.find(id).orElseThrow();
            assertEquals(12, recipe.level());
            assertEquals("excavation", recipe.job().id());
            assertNotNull(server.getRecipe(book.key(id)), id + " server recipe");
            var ids = recipe.ingredients().values().stream().map(ing -> ing.itemId()).toList();
            assertTrue(ids.contains(uncommon.get(i)), id + " consumes the Uncommon piece");
            assertTrue(ids.contains(finds.get(i)), id + " needs its Find");
            assertTrue(ids.contains("gem_setting"), id + " needs a Gem Setting");
        }
    }

    @Test
    void fourEpicPiecesUpgradeTheRarePiecesAtExcavation18WithoutAFind() {
        List<String> epic = List.of("telluric_helm", "telluric_cuirass", "telluric_leggings", "telluric_boots");
        List<String> rare = List.of("geologists_helm", "geologists_cuirass", "geologists_leggings", "geologists_boots");
        for (int i = 0; i < 4; i++) {
            String id = epic.get(i);
            assertEquals(Rarity.EPIC, items.get(id).rarity());
            assertEquals("rune:excavation_epic", items.get(id).armorSpec().orElseThrow().equipment());
            var recipe = book.find(id).orElseThrow();
            assertEquals(18, recipe.level());
            assertEquals("excavation", recipe.job().id());
            assertNotNull(server.getRecipe(book.key(id)), id + " server recipe");
            var ids = recipe.ingredients().values().stream().map(ing -> ing.itemId()).toList();
            assertTrue(ids.contains(rare.get(i)), id + " consumes the Rare piece");
            assertTrue(ids.contains("abyssal_plate"), id + " needs an Abyssal Plate");
            assertEquals(3, ids.size(), id + " has no Find");
        }
    }

    @Test
    void fourLegendaryPiecesNeedABlueprintAndUpgradeFromTheEpicPieces() {
        List<String> legendary = List.of("crown_of_the_deep_earth", "heart_of_the_earth", "dune_stride", "sand_step");
        List<String> epic = List.of("telluric_helm", "telluric_cuirass", "telluric_leggings", "telluric_boots");
        List<String> finds = List.of("fossil", "crystallized_soul", "fulgurite", "seashell");
        for (int i = 0; i < 4; i++) {
            String id = legendary.get(i);
            assertEquals(Rarity.LEGENDARY, items.get(id).rarity());
            assertEquals("rune:excavation_legendary", items.get(id).armorSpec().orElseThrow().equipment());
            var recipe = book.find(id).orElseThrow();
            assertTrue(recipe.blueprint(), id + " is a Blueprint recipe");
            assertEquals("excavation", recipe.job().id());
            var ids = recipe.ingredients().values().stream().map(ing -> ing.itemId()).toList();
            assertTrue(ids.contains(epic.get(i)), id + " consumes the Epic piece");
            assertTrue(ids.contains(finds.get(i)), id + " needs its Find");
            assertTrue(ids.contains("legendary_core"), id + " needs a Legendary Core");
            assertTrue(blueprints.find(id).isPresent(), id + " Blueprint");
        }
    }

    @Test
    void chargesGoUpPerFindCapAtTenAndResetAfterSixtySeconds() {
        AtomicLong now = new AtomicLong(1_000);
        Trove v = new Trove(10, 60_000, now::get);
        var id = java.util.UUID.randomUUID();
        for (int i = 0; i < 15; i++) {
            v.add(id);
        }
        assertEquals(10, v.charges(id));
        now.addAndGet(59_999);
        assertEquals(10, v.charges(id));
        now.addAndGet(1);
        assertEquals(0, v.charges(id));
    }

    private int pickup(Player player, Consumer<Item> setup) {
        var drop = player.getWorld().dropItem(player.getLocation(), items.create(items.get("ancient_bone"), 1));
        setup.accept(drop);
        server.getPluginManager().callEvent(new EntityPickupItemEvent(player, drop, 0));
        return trove.charges(player.getUniqueId());
    }

    @Test
    void aFindFromADigGivesACharge() {
        assertEquals(1, pickup(server.addPlayer(), d -> d.getPersistentDataContainer()
                .set(NamespacedKey.fromString("rune:find_natural"), PersistentDataType.BYTE, (byte) 1)));
    }

    @Test
    void aFindWithNoTagAndNoThrowerGivesNoCharge() {
        // dispenser, dropper and death drops look like this
        assertEquals(0, pickup(server.addPlayer(), d -> {}));
    }

    @Test
    void aFindThePlayerDroppedThemselvesGivesNoCharge() {
        Player player = server.addPlayer();
        assertEquals(0, pickup(player, d -> d.setThrower(player.getUniqueId())));
    }

    @Test
    void aFindThrownByAnotherPlayerGivesNoCharge() {
        Player player = server.addPlayer();
        Player other = server.addPlayer();
        assertEquals(0, pickup(player, d -> d.setThrower(other.getUniqueId())));
    }

    @Test
    void traitsFollowTheChargesAndStackAcrossPieces() {
        Player player = server.addPlayer();
        player.getInventory().setHelmet(items.create(items.get("diggers_cap"), 1));
        player.getInventory().setBoots(items.create(items.get("diggers_boots"), 1));

        assertEquals(0, loadout.wornTotal(player, TroveRules.DIG_SPEED), 1e-9, "no charge, no bonus");
        for (int i = 0; i < 5; i++) {
            trove.add(player.getUniqueId());
        }
        assertEquals(7.5, loadout.wornTotal(player, TroveRules.DIG_SPEED), 1e-9, "common 15% x 5/10");
        assertEquals(5, loadout.wornTotal(player, TroveRules.JUMP), 1e-9, "common 10% x 5/10");
        assertEquals(10, loadout.wornTotal(player, TroveRules.FALL_REDUCTION), 1e-9, "common 20% x 5/10");
        for (int i = 0; i < 10; i++) {
            trove.add(player.getUniqueId());
        }
        assertEquals(15, loadout.wornTotal(player, TroveRules.DIG_SPEED), 1e-9, "full charges");
        assertEquals(0, loadout.wornTotal(player, TroveRules.DAMAGE_REDUCTION), 1e-9, "no chestplate");
    }

    @Test
    void duneStrideBlueprintIsALegendaryExcavationQuestReward() {
        var defaults = com.alfgoto.rune.foundations.config.StructureLootConfig.defaults();
        assertTrue(defaults.entries().stream().anyMatch(e -> e.blueprint()
                && e.id().equals("dune_stride")
                && e.table().equals("rune:quests/excavation")
                && e.job().equals("excavation")
                && e.minLevel() == 25));
    }
}
