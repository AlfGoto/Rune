package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.triggers.BreakCause;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.SpeedBonuses;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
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

/** Overdrive: mining speed by Rank, food cost by Rank (a quarter for an area effect), nothing when starving. */
class OverdriveTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private WorldMock world;
    private Block stone;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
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
        stone = world.getBlockAt(1, 65, 0);
        stone.setType(Material.STONE);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private Rune rune() {
        return plugin.context().get(RuneRegistry.class).get(OverdriveModule.ID);
    }

    private void hold(String item, int rank) {
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        ItemStack stack = items.create(items.get(item), 1);
        if (rank > 0) {
            plugin.context().get(ToolLoadout.class).install(stack, rune(), rank);
        }
        player.getInventory().setItemInMainHand(stack);
    }

    /** The mining speed as SpeedListener puts it together: bonuses, then curses. */
    private double miningSpeed() {
        SpeedBonuses speed = plugin.context().get(SpeedBonuses.class);
        return (1 + speed.percent(player, stone) / 100) * speed.curseFactor(player);
    }

    /** The exhaustion one broken block adds. */
    private double cost(BreakCause cause) {
        player.setExhaustion(0);
        server.getPluginManager()
                .callEvent(new RuneBlockBreakEvent(player, stone, cause, player.getInventory().getItemInMainHand()));
        return player.getExhaustion();
    }

    @Test
    void cursedRuneForTools() {
        assertEquals(Rarity.CURSED, rune().rarity());
        assertEquals(3, rune().maxRank().orElseThrow());
        assertEquals(Set.of(Fit.PICKAXE, Fit.AXE, Fit.SHOVEL, Fit.HOE), rune().fits());
    }

    @Test
    void miningSpeedByRank() {
        double[] speed = {2, 3, 4};
        for (int rank = 1; rank <= 3; rank++) {
            hold("test_pickaxe", rank);
            assertEquals(speed[rank - 1], miningSpeed(), 1e-9);
        }
    }

    @Test
    void foodCostByRank() {
        for (int rank = 1; rank <= 3; rank++) {
            hold("test_pickaxe", rank);
            assertEquals(0.5 * rank, cost(BreakCause.TOOL), 1e-4);
        }
    }

    @Test
    void anAreaBlockCostsAQuarter() {
        for (int rank = 1; rank <= 3; rank++) {
            hold("test_pickaxe", rank);
            assertEquals(0.5 * rank * 0.25, cost(BreakCause.EFFECT), 1e-4);
        }
    }

    @Test
    void noCostWithoutTheRune() {
        hold("test_pickaxe", 0);
        assertEquals(0, cost(BreakCause.TOOL), 1e-9);
    }

    @Test
    void noBonusWithAnEmptyFoodBar() {
        hold("test_pickaxe", 3);
        assertEquals(4, miningSpeed(), 1e-9);
        player.setFoodLevel(0);
        assertEquals(1, miningSpeed(), 1e-9);
        player.setFoodLevel(1);
        assertEquals(4, miningSpeed(), 1e-9);
    }

    @Test
    void theMalusIsAppliedLastAndMultiplies() {
        // +100% from Runes and a -50% curse: x1, not +50%. Two curses multiply.
        List<Stacking.Source> sources = List.of(
                new Stacking.Source(SpeedBonuses.CURSE, 50), new Stacking.Source(SpeedBonuses.CURSE, 50));
        assertEquals(0.25, Stacking.curseFactor(SpeedBonuses.CURSE, sources), 1e-9);
        hold("test_pickaxe", 1);
        assertEquals(2, miningSpeed(), 1e-9);
        assertEquals(2 * 0.5, (1 + 100 / 100.0) * Stacking.curseFactor(SpeedBonuses.CURSE, sources.subList(0, 1)), 1e-9);
    }
}
