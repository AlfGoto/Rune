package com.alfgoto.rune.gameplay.durability;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.items.ArmorKind;
import com.alfgoto.rune.gameplay.items.ArmorSpec;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import org.bukkit.event.player.PlayerExpChangeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Mending and Renewal (issue #484). */
class RepairRunesTest {

    private ServerMock server;
    private PlayerMock player;
    private ItemRegistry items;
    private RuneRegistry runes;
    private ToolLoadout loadout;
    private RepairRunes repair;
    private int count;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        player = server.addPlayer();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        items = plugin.context().get(ItemRegistry.class);
        runes = plugin.context().get(RuneRegistry.class);
        loadout = plugin.context().get(ToolLoadout.class);
        repair = new RepairRunes(
                loadout,
                plugin.context().get(com.alfgoto.rune.gameplay.runes.ActiveEffects.class),
                plugin.context().get(com.alfgoto.rune.gameplay.items.BrokenToolListener.class));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private ItemStack pick(String rune, int rank, int damage) {
        ItemStack pick = items.create(
                items.register(RuneItem.tool(
                        "repair_pick_" + count++, Rarity.LEGENDARY, ToolKind.PICKAXE, "test_rune", ToolSpec.DEFAULT)),
                1);
        assertEquals(ToolLoadout.Result.INSTALLED, loadout.install(pick, runes.get(rune), rank));
        damage(pick, damage);
        return pick;
    }

    private static void damage(ItemStack stack, int damage) {
        Damageable meta = (Damageable) stack.getItemMeta();
        meta.setMaxDamage(100);
        meta.setDamage(damage);
        stack.setItemMeta(meta);
    }

    private static int damageOf(ItemStack stack) {
        return ((Damageable) stack.getItemMeta()).getDamage();
    }

    private int xp(int amount) {
        PlayerExpChangeEvent event = new PlayerExpChangeEvent(player, amount);
        server.getPluginManager().callEvent(event);
        repair.onExperience(event);
        return event.getAmount();
    }

    @Test
    void theRunesFitEveryToolAndArmorButNeverThePlayer() {
        for (String id : new String[] {"mending", "renewal"}) {
            assertFalse(runes.get(id).fits().contains(Fit.PLAYER));
            assertEquals(Fit.GEAR, runes.get(id).fits());
        }
        assertEquals(Rarity.UNCOMMON, runes.get("mending").item().rarity());
        assertEquals(Rarity.RARE, runes.get("renewal").item().rarity());
        assertEquals(4, runes.get("mending").effect().valueAt(1));
        assertEquals(1, runes.get("mending").maxRank().orElseThrow());
        assertEquals(5, runes.get("renewal").effect().valueAt(1));
        assertEquals(1, runes.get("renewal").maxRank().orElseThrow());
    }

    @Test
    void mendingRepairsWithPickedUpXpAndKeepsTheRest() {
        ItemStack pick = pick("mending", 1, 5); // 4 durability per XP: 2 XP repair 5 (8 >= 5)
        player.getInventory().setItemInMainHand(pick);
        assertEquals(8, xp(10));
        assertEquals(0, damageOf(player.getInventory().getItemInMainHand()));
    }

    @Test
    void mendingUsesAllTheXpWhenTheItemIsVeryDamaged() {
        player.getInventory().setItemInMainHand(pick("mending", 1, 50)); // 4 per XP
        assertEquals(0, xp(5));
        assertEquals(30, damageOf(player.getInventory().getItemInMainHand()));
    }

    @Test
    void mendingWorksOnWornArmor() {
        ItemStack boots = items.create(
                items.register(RuneItem.armor(
                        "repair_boots", Rarity.LEGENDARY, "test_rune", ArmorSpec.of(ArmorKind.BOOTS))),
                1);
        assertEquals(ToolLoadout.Result.INSTALLED, loadout.install(boots, runes.get("mending"), 1));
        damage(boots, 20);
        player.getInventory().setBoots(boots);
        assertEquals(0, xp(4));
        assertEquals(4, damageOf(player.getInventory().getBoots()));
    }

    @Test
    void aBrokenItemIsNeverRepaired() {
        ItemStack pick = pick("mending", 1, 100); // 100 / 100 = Broken
        player.getInventory().setItemInMainHand(pick);
        assertEquals(10, xp(10));
        assertEquals(100, damageOf(player.getInventory().getItemInMainHand()));
        ItemStack renewal = pick("renewal", 1, 100);
        player.getInventory().setItemInMainHand(renewal);
        repair.renew(player);
        assertEquals(100, damageOf(player.getInventory().getItemInMainHand()));
    }

    @Test
    void renewalRepairsItsValueEachStepAndStopsAtZero() {
        player.getInventory().setItemInMainHand(pick("renewal", 1, 10));
        repair.renew(player);
        assertEquals(5, damageOf(player.getInventory().getItemInMainHand()));
        for (int i = 0; i < 5; i++) {
            repair.renew(player);
        }
        assertEquals(0, damageOf(player.getInventory().getItemInMainHand()));
    }
}
