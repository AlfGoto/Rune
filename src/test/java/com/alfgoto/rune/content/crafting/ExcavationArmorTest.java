package com.alfgoto.rune.content.crafting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.finds.Vein;
import com.alfgoto.rune.gameplay.finds.VeinRules;
import com.alfgoto.rune.gameplay.items.ArmorKind;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import net.kyori.adventure.text.Component;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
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
    private Vein vein;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        items = plugin.context().get(ItemRegistry.class);
        book = plugin.context().get(RecipeBook.class);
        loadout = plugin.context().get(ToolLoadout.class);
        vein = plugin.context().get(Vein.class);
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
    void chargesGoUpPerFindCapAtTenAndResetAfterSixtySeconds() {
        AtomicLong now = new AtomicLong(1_000);
        Vein v = new Vein(10, 60_000, now::get);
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

    @Test
    void aFindPickupAddsACharge() {
        Player player = server.addPlayer();
        var drop = player.getWorld().dropItem(player.getLocation(), items.create(items.get("ancient_bone"), 1));
        server.getPluginManager().callEvent(new EntityPickupItemEvent(player, drop, 0));
        assertEquals(1, vein.charges(player.getUniqueId()));
    }

    @Test
    void aFindThePlayerDroppedThemselvesGivesNoCharge() {
        Player player = server.addPlayer();
        var drop = player.getWorld().dropItem(player.getLocation(), items.create(items.get("ancient_bone"), 1));
        drop.setThrower(player.getUniqueId());
        server.getPluginManager().callEvent(new EntityPickupItemEvent(player, drop, 0));
        assertEquals(0, vein.charges(player.getUniqueId()));
    }

    @Test
    void aFindFromThePlayersOwnDeathDropGivesNoCharge() {
        Player player = server.addPlayer();
        var death = new PlayerDeathEvent(player, DamageSource.builder(DamageType.GENERIC).build(), List.of(), 0, (Component) null, false);
        server.getPluginManager().callEvent(death);
        var drop = player.getWorld().dropItem(player.getLocation(), items.create(items.get("ancient_bone"), 1));
        server.getPluginManager().callEvent(new ItemSpawnEvent(drop));
        server.getPluginManager().callEvent(new EntityPickupItemEvent(player, drop, 0));
        assertEquals(0, vein.charges(player.getUniqueId()));
    }

    @Test
    void traitsFollowTheChargesAndStackAcrossPieces() {
        Player player = server.addPlayer();
        player.getInventory().setHelmet(items.create(items.get("diggers_cap"), 1));
        player.getInventory().setBoots(items.create(items.get("diggers_boots"), 1));

        assertEquals(0, loadout.wornTotal(player, VeinRules.DIG_SPEED), 1e-9, "no charge, no bonus");
        for (int i = 0; i < 5; i++) {
            vein.add(player.getUniqueId());
        }
        assertEquals(7.5, loadout.wornTotal(player, VeinRules.DIG_SPEED), 1e-9, "common 15% x 5/10");
        assertEquals(5, loadout.wornTotal(player, VeinRules.JUMP), 1e-9, "common 10% x 5/10");
        assertEquals(10, loadout.wornTotal(player, VeinRules.FALL_REDUCTION), 1e-9, "common 20% x 5/10");
        for (int i = 0; i < 10; i++) {
            vein.add(player.getUniqueId());
        }
        assertEquals(15, loadout.wornTotal(player, VeinRules.DIG_SPEED), 1e-9, "full charges");
        assertEquals(0, loadout.wornTotal(player, VeinRules.DAMAGE_REDUCTION), 1e-9, "no chestplate");
    }
}
