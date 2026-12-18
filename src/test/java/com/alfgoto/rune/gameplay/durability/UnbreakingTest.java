package com.alfgoto.rune.gameplay.durability;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.items.ArmorKind;
import com.alfgoto.rune.gameplay.items.ArmorSpec;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class UnbreakingTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private ItemRegistry items;
    private RuneRegistry runes;
    private ToolLoadout loadout;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        items = plugin.context().get(ItemRegistry.class);
        runes = plugin.context().get(RuneRegistry.class);
        loadout = plugin.context().get(ToolLoadout.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void noPercentKeepsTheDamage() {
        assertEquals(10, Unbreaking.damage(10, 0, () -> 0.0));
        assertEquals(0, Unbreaking.damage(0, 50, () -> 0.0));
    }

    @Test
    void eachPointIsSparedWithTheChance() {
        assertEquals(0, Unbreaking.damage(10, 25, () -> 0.1)); // 10 < 25: every point spared
        assertEquals(10, Unbreaking.damage(10, 25, () -> 0.9)); // 90 >= 25: none spared
    }

    @Test
    void aNegativePercentCostsMoreDurability() {
        assertEquals(20, Unbreaking.damage(10, -50, () -> 0.1)); // 10 < 50: every point costs one more
        assertEquals(10, Unbreaking.damage(10, -50, () -> 0.9)); // 90 >= 50: no extra
        assertEquals(30, Unbreaking.damage(10, -200, () -> 0.9)); // 200%: two more each
    }

    @Test
    void aHundredPercentSparesEverything() {
        assertEquals(0, Unbreaking.damage(50, 100, () -> 0.999));
        assertEquals(0, Unbreaking.damage(50, 250, () -> 0.999)); // capped
    }

    @Test
    void roughlyAQuarterLessOverManyUses() {
        java.util.Random random = new java.util.Random(7);
        int lost = Unbreaking.damage(100_000, 25, random::nextDouble);
        assertTrue(Math.abs(lost - 75_000) < 1_500, "lost " + lost);
    }

    @Test
    void theRuneHasTheDocsValues() {
        var unbreaking = runes.get("unbreaking");
        assertEquals(Rarity.UNCOMMON, unbreaking.item().rarity());
        assertEquals(25, unbreaking.effect().valueAt(1));
        assertEquals(100, unbreaking.effect().valueAt(4)); // Max Rank 4: -25% per Rank
        assertEquals(4, unbreaking.effect().values().maxRank().orElseThrow());
    }

    private ItemStack tool(int rank) {
        ItemStack pick = items.create(
                items.register(RuneItem.tool(
                        "unbreaking_pick_" + rank, Rarity.LEGENDARY, ToolKind.PICKAXE, "test_rune", ToolSpec.DEFAULT)),
                1);
        if (rank > 0) {
            assertEquals(ToolLoadout.Result.INSTALLED, loadout.install(pick, runes.get("unbreaking"), rank));
        }
        return pick;
    }

    @Test
    @SuppressWarnings("deprecation")
    void rankFourToolLosesNoDurabilityAndPlainToolLosesAll() {
        PlayerItemDamageEvent plain = new PlayerItemDamageEvent(player, tool(0), 20);
        server.getPluginManager().callEvent(plain);
        assertEquals(20, plain.getDamage());
        assertFalse(plain.isCancelled());

        PlayerItemDamageEvent unbreaking = new PlayerItemDamageEvent(player, tool(4), 20);
        server.getPluginManager().callEvent(unbreaking);
        assertTrue(unbreaking.isCancelled()); // 100%: nothing is lost
    }

    private ItemStack armor(int rank) {
        ItemStack piece = items.create(
                items.register(RuneItem.armor("unbreaking_chest_" + rank, Rarity.LEGENDARY, "test_rune",
                        ArmorSpec.of(ArmorKind.CHESTPLATE))),
                1);
        if (rank > 0) {
            assertEquals(ToolLoadout.Result.INSTALLED, loadout.install(piece, runes.get("unbreaking"), rank));
        }
        return piece;
    }

    @Test
    @SuppressWarnings("deprecation")
    void armorLosesLessDurabilityWithUnbreaking() {
        PlayerItemDamageEvent plain = new PlayerItemDamageEvent(player, armor(0), 20);
        server.getPluginManager().callEvent(plain);
        assertEquals(20, plain.getDamage());
        assertFalse(plain.isCancelled());

        PlayerItemDamageEvent unbreaking = new PlayerItemDamageEvent(player, armor(4), 20);
        server.getPluginManager().callEvent(unbreaking);
        assertTrue(unbreaking.isCancelled()); // 100%: nothing is lost
    }

    @Test
    @SuppressWarnings("deprecation")
    void rankOneToolLosesLessOnAverage() {
        ItemStack pick = tool(1);
        int total = 0;
        for (int i = 0; i < 400; i++) {
            PlayerItemDamageEvent event = new PlayerItemDamageEvent(player, pick, 10);
            server.getPluginManager().callEvent(event);
            total += event.isCancelled() ? 0 : event.getDamage();
        }
        assertTrue(total < 4000 * 0.85 && total > 4000 * 0.65, "lost " + total + " of 4000");
    }
}
