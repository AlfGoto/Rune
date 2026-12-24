package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.SpeedBonuses;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.weapons.AttackSpeed;
import com.alfgoto.rune.gameplay.weapons.WeaponStats;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Rooted: the bonus standing still, the curse walking, on a weapon and on a tool. */
class RootedTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private WorldMock world;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        // MockBukkit SKIPS a test on what it lacks: the player joins before the plugin loads (no getVirtualHost for
        // the pack join listener), in a world that has populators (Custom ores).
        world = new WorldMock() {
            @Override
            public List<BlockPopulator> getPopulators() {
                return new ArrayList<>();
            }
        };
        server.addWorld(world);
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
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
        server.getScheduler().performTicks(30);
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

    /** The mining speed of {@code block}, as SpeedListener puts it together: bonuses, then curses. */
    private double miningSpeed(Block block) {
        SpeedBonuses speed = plugin.context().get(SpeedBonuses.class);
        return (1 + speed.percent(player, block) / 100) * speed.curseFactor(player);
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
            walk();
            assertEquals(walking[rank - 1], AttackSpeed.multiplier(sources()), 1e-9);
        }
    }

    @Test
    void miningSpeedByRank() {
        Block stone = world.getBlockAt(1, 65, 0);
        stone.setType(Material.STONE);
        double[] still = {1.5, 2, 2.5};
        double[] walking = {0.75, 0.5, 0.25};
        for (int rank = 1; rank <= 3; rank++) {
            hold("test_pickaxe", rank);
            stand();
            assertEquals(still[rank - 1], miningSpeed(stone), 1e-9);
            walk();
            assertEquals(walking[rank - 1], miningSpeed(stone), 1e-9);
        }
    }

    @Test
    void aWeaponGetsNoMiningSpeed() {
        Block stone = world.getBlockAt(1, 65, 0);
        stone.setType(Material.STONE);
        for (String weapon : List.of("test_sword", "test_bow", "starfall_wand")) {
            hold(weapon, 3);
            stand();
            assertEquals(1, miningSpeed(stone), 1e-9, weapon);
            walk();
            assertEquals(1, miningSpeed(stone), 1e-9, weapon);
        }
    }

    @Test
    void aShovelAndAHoeGetNoAttackSpeed() {
        for (String tool : List.of("flint_spade", "flint_hoe")) {
            hold(tool, 3);
            stand();
            assertEquals(1, AttackSpeed.multiplier(sources()), 1e-9, tool);
            walk();
            assertEquals(1, AttackSpeed.multiplier(sources()), 1e-9, tool);
        }
    }

    @Test
    void anAxeGetsBoth() {
        Block stone = world.getBlockAt(1, 65, 0);
        stone.setType(Material.STONE);
        hold("test_axe", 3);
        stand();
        assertEquals(2.5, AttackSpeed.multiplier(sources()), 1e-9);
        assertEquals(2.5, miningSpeed(stone), 1e-9);
        walk();
        assertEquals(0.25, AttackSpeed.multiplier(sources()), 1e-9);
        assertEquals(0.25, miningSpeed(stone), 1e-9);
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
        assertEquals(1, AttackSpeed.multiplier(sources()), 1e-9);
        walk();
        assertEquals(1, AttackSpeed.multiplier(sources()), 1e-9);
    }
}
