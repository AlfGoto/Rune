package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.weapons.AttackSpeed;
import com.alfgoto.rune.gameplay.weapons.WeaponStats;
import com.alfgoto.rune.text.Rarity;
import java.util.List;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Rooted: the bonus standing still, the curse walking, on a weapon and on a tool. */
class RootedTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private World world;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        world = server.addSimpleWorld("rooted");
        player = server.addPlayer();
        player.teleport(new Location(world, 0, 65, 0));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private Rune rune() {
        return plugin.context().get(RuneRegistry.class).get(RootedModule.ID);
    }

    private ItemStack hold(String item, int rank) {
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        ItemStack stack = items.create(items.get(item), 1);
        if (rank > 0) {
            plugin.context().get(ToolLoadout.class).install(stack, rune(), rank);
        }
        player.getInventory().setItemInMainHand(stack);
        return stack;
    }

    private void stand() {
        server.getScheduler().performTicks(20);
    }

    private void walk() {
        for (int i = 0; i < 10; i++) {
            player.teleport(player.getLocation().add(0.2, 0, 0));
            server.getScheduler().performTicks(2);
        }
    }

    private List<Stacking.Source> sources() {
        return plugin.context().get(ActiveEffects.class).tool(player);
    }

    /** What every modifier of the plugin leaves of the attribute (1 = untouched). */
    private double factor(Attribute attribute) {
        return player.getAttribute(attribute).getModifiers().stream()
                .filter(modifier -> modifier.getKey().getNamespace().equals("rune"))
                .mapToDouble(modifier -> 1 + modifier.getAmount())
                .reduce(1, (a, b) -> a * b);
    }

    @Test
    void cursedRuneForWeaponsAndTools() {
        assertEquals(Rarity.CURSED, rune().rarity());
        assertEquals(3, rune().maxRank().orElseThrow());
        assertEquals(
                Set.of(Fit.SWORD_LIKE, Fit.BOW_LIKE, Fit.PICKAXE, Fit.AXE, Fit.SHOVEL, Fit.HOE), rune().fits());
    }

    @Test
    void weaponAttackSpeedByRank() {
        double[] still = {1.5, 2, 2.5};
        double[] walking = {0.75, 0.5, 0.25};
        for (int rank = 1; rank <= 3; rank++) {
            hold("test_sword", rank);
            stand();
            assertEquals(still[rank - 1], AttackSpeed.multiplier(sources()), 1e-9);
            assertEquals(still[rank - 1], factor(Attribute.ATTACK_SPEED), 1e-9);
            walk();
            assertEquals(walking[rank - 1], AttackSpeed.multiplier(sources()), 1e-9);
            assertEquals(walking[rank - 1], factor(Attribute.ATTACK_SPEED), 1e-9);
        }
    }

    @Test
    void miningSpeedByRankAndItChangesInTheMiddleOfABlock() {
        Block stone = world.getBlockAt(1, 65, 0);
        stone.setType(Material.STONE);
        double[] still = {1.5, 2, 2.5};
        double[] walking = {0.75, 0.5, 0.25};
        for (int rank = 1; rank <= 3; rank++) {
            ItemStack pick = hold("test_pickaxe", rank);
            stand();
            server.getPluginManager().callEvent(new BlockDamageEvent(player, stone, null, pick, false));
            assertEquals(still[rank - 1], factor(Attribute.BLOCK_BREAK_SPEED), 1e-9);
            walk();
            assertEquals(walking[rank - 1], factor(Attribute.BLOCK_BREAK_SPEED), 1e-9);
        }
    }

    @Test
    void theCurseIsAppliedAfterEveryBonus() {
        List<Stacking.Source> sources = List.of(
                new Stacking.Source(AttackSpeed.EFFECT, 100),
                new Stacking.Source(AttackSpeed.CURSE, 50),
                new Stacking.Source(AttackSpeed.CURSE, 50));
        // x2 from the bonus, then two curses that multiply.
        assertEquals(0.5, AttackSpeed.multiplier(sources), 1e-9);
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        var base = items.toolStats(items.get("test_sword")).orElseThrow();
        assertEquals(base.attackSpeed() * 0.5, WeaponStats.of(base, sources).attackSpeed(), 1e-9);
    }

    @Test
    void anItemWithoutItIsUntouched() {
        hold("test_sword", 0);
        stand();
        assertEquals(1, factor(Attribute.ATTACK_SPEED), 1e-9);
        walk();
        assertEquals(1, factor(Attribute.ATTACK_SPEED), 1e-9);
    }
}
