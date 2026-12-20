package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.trees.TreeScan;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.text.Rarity;
import java.util.List;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/** Boomerang and Great Fell: the Rune numbers, and the Great Fell tree scan. */
class ActiveFellingRunesTest {

    private ServerMock server;
    private RunePlugin plugin;
    private World world;
    private RuneRegistry runes;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        world = server.addSimpleWorld("greatfell");
        runes = plugin.context().get(RuneRegistry.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private void trunk(int x, int z, int height) {
        for (int y = 10; y < 10 + height; y++) {
            world.getBlockAt(x, y, z).setType(Material.OAK_LOG);
        }
        world.getBlockAt(x, 10 + height, z).setType(Material.OAK_LEAVES);
    }

    @Test
    void boomerangIsEpicActiveRuneForThreeToolsWithNoMaxRankAndNoCooldown() {
        var rune = runes.get("boomerang");
        assertEquals(Rarity.EPIC, rune.rarity());
        assertEquals(Set.of(Fit.AXE, Fit.PICKAXE, Fit.SHOVEL, Fit.SWORD_LIKE), rune.fits());
        assertTrue(rune.isActive());
        assertTrue(rune.maxRank().isEmpty());
        assertEquals(5, rune.effect().valueAt(1));
        assertEquals(6, rune.effect().valueAt(2));
        assertEquals(8, rune.effect().valueAt(3));
        assertEquals(10, rune.effect().valueAt(4));
        assertEquals(12, rune.effect().valueAt(5));
        assertEquals(32, rune.effect().valueAt(15));
        assertEquals(0, rune.cooldownSeconds(1));
        assertEquals(0, rune.cooldownSeconds(5));
    }

    @Test
    void boomerangStopsOnPlacedAndUnharvestableBlocksAndFliesThroughLeavesOnlyForTheAxe() {
        var tracker = plugin.context().get(com.alfgoto.rune.foundations.blocktracking.BlockTracker.class);
        org.bukkit.Location eye = new org.bukkit.Location(world, 0.5, 11.5, 0.5);
        eye.setDirection(new org.bukkit.util.Vector(1, 0, 0)); // looks along +x
        var player = (org.bukkit.entity.Player) java.lang.reflect.Proxy.newProxyInstance(
                getClass().getClassLoader(),
                new Class<?>[] {org.bukkit.entity.Player.class},
                (proxy, method, args) -> "getEyeLocation".equals(method.getName()) ? eye.clone() : null);
        for (int x = 1; x <= 4; x++) {
            world.getBlockAt(x, 11, 0).setType(Material.AIR);
        }
        Block eyeLine = world.getBlockAt(3, 11, 0);
        eyeLine.setType(Material.STONE);
        // natural + harvestable: it is the target
        assertEquals(java.util.Optional.of(eyeLine),
                com.alfgoto.rune.gameplay.woodcutting.Boomerang.firstBlock(player, 6, tracker, false, b -> true));
        // not harvestable: it stops the tool, nothing breaks
        assertTrue(com.alfgoto.rune.gameplay.woodcutting.Boomerang.firstBlock(player, 6, tracker, false, b -> false)
                .isEmpty());
        // out of range
        assertTrue(com.alfgoto.rune.gameplay.woodcutting.Boomerang.firstBlock(player, 2, tracker, false, b -> true)
                .isEmpty());
        // placed: it stops the tool
        tracker.add(eyeLine, com.alfgoto.rune.foundations.blocktracking.BlockTag.PLACED);
        assertTrue(com.alfgoto.rune.gameplay.woodcutting.Boomerang.firstBlock(player, 6, tracker, false, b -> true)
                .isEmpty());
        // leaves in front of a natural stone: the axe goes through, a pickaxe is stopped by them (leaves are not harvestable)
        tracker.remove(eyeLine, com.alfgoto.rune.foundations.blocktracking.BlockTag.PLACED);
        world.getBlockAt(2, eyeLine.getY(), 0).setType(Material.OAK_LEAVES);
        assertEquals(java.util.Optional.of(eyeLine),
                com.alfgoto.rune.gameplay.woodcutting.Boomerang.firstBlock(
                        player, 6, tracker, true, b -> b.getType() == Material.STONE));
        assertTrue(com.alfgoto.rune.gameplay.woodcutting.Boomerang.firstBlock(
                        player, 6, tracker, false, b -> b.getType() == Material.STONE)
                .isEmpty());
    }

    @Test
    void greatFellIsLegendaryActiveAxeRuneWithRadius6_9_12AndCooldown60To20() {
        var rune = runes.get("great_fell");
        assertEquals(Rarity.LEGENDARY, rune.rarity());
        assertEquals(Set.of(Fit.AXE), rune.fits());
        assertTrue(rune.isActive());
        assertEquals(6, rune.effect().valueAt(1));
        assertEquals(9, rune.effect().valueAt(2));
        assertEquals(12, rune.effect().valueAt(3));
        assertEquals(60, rune.cooldownSeconds(1));
        assertEquals(20, rune.cooldownSeconds(3));
    }

    @Test
    void scanForestTakesEveryTreeInRadiusWholeAndLeavesTheOthers() {
        trunk(0, 0, 4);
        trunk(4, 0, 4);
        trunk(30, 0, 4);
        TreeScan scan = plugin.context().get(TreeScan.class);
        List<Block> blocks = scan.scanForest(world.getBlockAt(2, 10, 0), 6, 200, 600);
        // two trees of 4 logs + 1 leaf; the far tree is out of range
        assertEquals(10, blocks.size());
        assertTrue(blocks.contains(world.getBlockAt(0, 10, 0)));
        assertTrue(blocks.contains(world.getBlockAt(4, 14, 0)));
    }

    @Test
    void scanForestStartsFromTheLowestLogEvenWhenOnlyTheTopIsInRadius() {
        trunk(0, 0, 10);
        TreeScan scan = plugin.context().get(TreeScan.class);
        // the center is 8 blocks above the base: only the upper logs are within radius 3
        List<Block> blocks = scan.scanForest(world.getBlockAt(0, 18, 0), 3, 200, 600);
        assertEquals(11, blocks.size());
        assertTrue(blocks.contains(world.getBlockAt(0, 10, 0)));
    }

    @Test
    void scanForestStopsAtMaxBlocks() {
        trunk(0, 0, 20);
        TreeScan scan = plugin.context().get(TreeScan.class);
        assertEquals(5, scan.scanForest(world.getBlockAt(0, 10, 0), 6, 200, 5).size());
    }
}
