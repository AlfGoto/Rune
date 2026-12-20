package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.ToolStats;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import io.papermc.paper.datacomponent.DataComponentTypes;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/** Sword and dagger Rune weapons (docs/jobs/combat-archery.md, "Weapon families" and "Base stats"). */
class SwordLikeWeaponsTest {

    private ServerMock server;
    private RunePlugin plugin;
    private ItemRegistry items;
    private ToolLoadout loadout;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        items = plugin.context().get(ItemRegistry.class);
        loadout = plugin.context().get(ToolLoadout.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private ToolStats stats(String id) {
        return items.toolStats(items.get(id)).orElseThrow();
    }

    @Test
    void commonSwordAndDaggerUseTheStoneBaseStats() {
        ToolStats sword = stats("test_sword");
        assertEquals(ToolKind.SWORD, sword.kind());
        assertEquals(5.0, sword.damage());
        assertEquals(1.6, sword.attackSpeed());
        assertEquals(131, sword.durability());
        ToolStats dagger = stats("test_dagger");
        assertEquals(ToolKind.DAGGER, dagger.kind());
        assertEquals(5.0 * 0.45, dagger.damage(), 1e-9);
        assertEquals(3.2, dagger.attackSpeed());
    }

    @Test
    void theStackHitsWithTheBaseDamageAndAttackSpeed() {
        // Vanilla attributes: the player has 1 damage and 4 attack speed, the item adds the rest.
        ItemStack sword = items.create(items.get("test_sword"), 1);
        var modifiers = sword.getData(DataComponentTypes.ATTRIBUTE_MODIFIERS).modifiers();
        assertEquals(
                5.0 - 1,
                modifiers.stream().filter(m -> m.attribute() == Attribute.ATTACK_DAMAGE).findFirst().orElseThrow()
                        .modifier().getAmount());
        assertEquals(
                1.6 - 4,
                modifiers.stream().filter(m -> m.attribute() == Attribute.ATTACK_SPEED).findFirst().orElseThrow()
                        .modifier().getAmount(),
                1e-9);
    }

    @Test
    void damageFollowsTheHarvestTierAndAxeKeepsItsOwnStats() {
        RuneItem diamond = RuneItem.tool("tmp_rare_sword", Rarity.RARE, ToolKind.SWORD, "test_sword",
                ToolSpec.DEFAULT);
        RuneItem netherite = RuneItem.tool("tmp_epic_sword", Rarity.EPIC, ToolKind.SWORD, "test_sword",
                ToolSpec.DEFAULT);
        RuneItem iron = RuneItem.tool("tmp_uncommon_sword", Rarity.UNCOMMON, ToolKind.SWORD, "test_sword",
                ToolSpec.DEFAULT);
        assertEquals(6.0, items.toolStats(iron).orElseThrow().damage());
        assertEquals(7.0, items.toolStats(diamond).orElseThrow().damage());
        assertEquals(8.0, items.toolStats(netherite).orElseThrow().damage());
        assertEquals(0.9, stats("test_axe").attackSpeed());
    }

    @Test
    void aSwordLikeRuneFitsASwordADaggerAndAnAxeButNotAPickaxe() {
        RuneRegistry runes = plugin.context().get(RuneRegistry.class);
        Rune rune = runes.register(new Rune(
                new RuneItem("test_sword_like_rune", Rarity.COMMON, Material.PAPER, "test_rune"),
                Effect.named("test_sword_like_rune").with(5, 5, 4),
                Set.of(Fit.SWORD_LIKE)));
        for (String id : new String[] {"test_sword", "test_dagger", "test_axe"}) {
            ItemStack tool = items.create(items.get(id), 1);
            assertTrue(loadout.fits(tool, rune), id);
            assertEquals(ToolLoadout.Result.INSTALLED, loadout.install(tool, rune, 1), id);
        }
        assertEquals(
                false, loadout.fits(items.create(items.get("test_pickaxe"), 1), rune));
    }

    @Test
    void anAxeOnlyRuneDoesNotFitASword() {
        RuneRegistry runes = plugin.context().get(RuneRegistry.class);
        Rune rune = runes.register(new Rune(
                new RuneItem("test_axe_only_rune", Rarity.COMMON, Material.PAPER, "test_rune"),
                Effect.named("test_axe_only_rune").with(5, 5, 4),
                Set.of(Fit.AXE)));
        assertTrue(loadout.fits(items.create(items.get("test_axe"), 1), rune));
        assertFalse(loadout.fits(items.create(items.get("test_sword"), 1), rune));
    }

    @Test
    void daggerInTheMainHandGivesTenPercentMoveSpeedAndItIsGoneWhenPutAway() {
        Player player = server.addPlayer();
        double base = player.getAttribute(Attribute.MOVEMENT_SPEED).getValue();
        Heartbeat heartbeat = plugin.context().get(Heartbeat.class);

        player.getInventory().setItemInMainHand(items.create(items.get("test_dagger"), 1));
        heartbeat.tick();
        heartbeat.tick();
        assertEquals(base * 1.1, player.getAttribute(Attribute.MOVEMENT_SPEED).getValue(), 1e-9);

        player.getInventory().setItemInMainHand(items.create(items.get("test_sword"), 1));
        heartbeat.tick();
        heartbeat.tick();
        assertEquals(base, player.getAttribute(Attribute.MOVEMENT_SPEED).getValue(), 1e-9);
    }
}
