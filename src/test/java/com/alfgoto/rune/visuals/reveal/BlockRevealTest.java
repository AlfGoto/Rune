package com.alfgoto.rune.visuals.reveal;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.RunePlugin;
import java.util.List;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class BlockRevealTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private Block block;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        player = server.addPlayer();
        block = player.getWorld().getBlockAt(0, 64, 0);
        block.setType(Material.DIAMOND_ORE);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private BlockReveal reveal() {
        return plugin.context().get(BlockReveal.class);
    }

    private long displays() {
        return player.getWorld().getEntitiesByClass(BlockDisplay.class).size();
    }

    @Test
    void outlinesAreRemovedWhenTimeIsUp() {
        reveal().reveal(player, List.of(block), 40, Color.AQUA);
        assertEquals(1, reveal().count(player.getUniqueId()));
        assertEquals(1, displays());

        server.getScheduler().performTicks(40);

        assertEquals(0, reveal().count(player.getUniqueId()));
        assertEquals(0, displays());
    }

    @Test
    void outlinesAreRemovedWhenPlayerLeaves() {
        reveal().reveal(player, List.of(block), 400, Color.AQUA);
        player.disconnect();
        assertEquals(0, displays());
    }

    private Block ore(int x) {
        Block b = player.getWorld().getBlockAt(x, 64, 0);
        b.setType(Material.IRON_ORE);
        return b;
    }

    @Test
    void forgetRemovesOnlyThatBlock() {
        Block other = ore(5);
        reveal().reveal(player, List.of(block, other), 400, Color.AQUA);

        reveal().forget(block);
        server.getScheduler().performOneTick();

        assertEquals(1, reveal().count(player.getUniqueId()));
        assertEquals(1, displays());
    }

    @Test
    void forgetRemovesOutlineForEveryPlayer() {
        PlayerMock other = server.addPlayer();
        reveal().reveal(player, List.of(block), 400, Color.AQUA);
        reveal().reveal(other, List.of(block), 400, Color.AQUA);

        reveal().forget(block);
        server.getScheduler().performOneTick();

        assertEquals(0, reveal().count(player.getUniqueId()));
        assertEquals(0, reveal().count(other.getUniqueId()));
        assertEquals(0, displays());
    }

    @Test
    void explosionRemovesOutlineOfDestroyedBlocks() {
        Block other = ore(5);
        reveal().reveal(player, List.of(block, other), 400, Color.AQUA);

        new BlockRevealModule.BreakListener(reveal())
                .onEntityExplode(new EntityExplodeEvent(
                        player, block.getLocation(), new java.util.ArrayList<>(List.of(block)), 1f,
                        org.bukkit.ExplosionResult.DESTROY));
        server.getScheduler().performOneTick();

        assertEquals(1, reveal().count(player.getUniqueId()));
        assertEquals(1, displays());
    }

    @Test
    void forgetIsBatchedIntoOneTask() {
        List<Block> vein = List.of(ore(1), ore(2), ore(3));
        reveal().reveal(player, vein, 400, Color.AQUA);
        int before = server.getScheduler().getPendingTasks().size();

        vein.forEach(reveal()::forget);

        assertEquals(before + 1, server.getScheduler().getPendingTasks().size());
        server.getScheduler().performOneTick();
        assertEquals(0, reveal().count(player.getUniqueId()));
        assertEquals(0, displays());
    }

    @Test
    void forgettingEverythingCancelsTheTimer() {
        reveal().reveal(player, List.of(block), 400, Color.AQUA);
        reveal().forget(block);
        server.getScheduler().performOneTick();

        assertEquals(0, server.getScheduler().getPendingTasks().size());
    }

    @Test
    void revealingTwiceKeepsOneDisplay() {
        reveal().reveal(player, List.of(block), 400, Color.AQUA);
        reveal().reveal(player, List.of(block), 400, Color.AQUA);

        assertEquals(1, reveal().count(player.getUniqueId()));
        assertEquals(1, displays());
    }

    @Test
    void revealingAgainExtendsTheEndTime() {
        reveal().reveal(player, List.of(block), 40, Color.AQUA);
        server.getScheduler().performTicks(30);
        reveal().reveal(player, List.of(block), 40, Color.AQUA);

        server.getScheduler().performTicks(30); // 60 ticks in: the first timer would have ended
        assertEquals(1, reveal().count(player.getUniqueId()));

        server.getScheduler().performTicks(10);
        assertEquals(0, reveal().count(player.getUniqueId()));
        assertEquals(0, displays());
    }

    @Test
    void outlinesAreRemovedOnDisable() {
        reveal().reveal(player, List.of(block), 400, Color.AQUA);
        server.getPluginManager().disablePlugin(plugin);
        assertEquals(0, displays());
    }
}
