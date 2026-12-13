package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.trees.TreeScan;
import com.alfgoto.rune.foundations.triggers.BreakCause;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.foundations.triggers.Triggers;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Timberfall: a sneaking break fells only the block broken (docs/design-decisions.md). */
class TimberfallSneakTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private World world;
    private final List<Block> broken = new ArrayList<>();

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        world = server.addSimpleWorld("timber");
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private void chop() {
        var items = plugin.context().get(ItemRegistry.class);
        BlockBreaker multi = new BlockBreaker(plugin.context().get(Triggers.class), (p, block) -> {
            broken.add(block);
            block.setType(Material.AIR);
            return true;
        });
        ItemStack tool = items.create(items.get("timberfall"), 1);
        for (int y = 10; y < 15; y++) {
            world.getBlockAt(0, y, 0).setType(Material.OAK_LOG);
        }
        player.getInventory().setItemInMainHand(tool);
        new TimberfallListener(
                        items,
                        plugin.context().get(ActiveEffects.class),
                        plugin.context().get(BlockTracker.class),
                        plugin.context().get(TreeScan.class),
                        multi,
                        stack -> false)
                .onBlockBreak(new RuneBlockBreakEvent(player, world.getBlockAt(0, 10, 0), BreakCause.TOOL, tool));
    }

    @Test
    void sneakingFellsOnlyTheBlockBrokenAndStandingUpFellsTheTree() {
        player.setSneaking(true);
        chop();
        assertEquals(0, broken.size());
        player.setSneaking(false);
        chop();
        assertEquals(4, broken.size());
    }
}
