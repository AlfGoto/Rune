package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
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

/** Plow: the Rune and the area it tills. */
class PlowTest {

    private RunePlugin plugin;
    private World world;

    @BeforeEach
    void setUp() {
        ServerMock server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        world = server.addSimpleWorld("plow");
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private void ground(Material type) {
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                world.getBlockAt(x, 63, z).setType(type);
                world.getBlockAt(x, 64, z).setType(Material.AIR);
                world.getBlockAt(x, 62, z).setType(Material.DIRT);
            }
        }
    }

    @Test
    void isAnUncommonHoeRuneWithAGrowingSquareAndAFixedCooldown() {
        var rune = plugin.context().get(RuneRegistry.class).get("plow");
        assertEquals(Rarity.UNCOMMON, rune.rarity());
        assertEquals(Set.of(Fit.HOE), rune.fits());
        assertEquals(4, rune.maxRank().getAsInt());
        assertEquals(1, rune.effect().valueAt(1));
        assertEquals(4, rune.effect().valueAt(4));
        assertEquals(3, rune.cooldownSeconds(1));
        assertEquals(3, rune.cooldownSeconds(4));
    }

    @Test
    void squareGrowsWithRadius() {
        ground(Material.GRASS_BLOCK);
        Block center = world.getBlockAt(0, 63, 0);
        assertEquals(9, PlowModule.targets(center, 1).size());
        assertEquals(25, PlowModule.targets(center, 2).size());
        assertEquals(49, PlowModule.targets(center, 3).size());
        assertEquals(81, PlowModule.targets(center, 4).size());
    }

    @Test
    void sameHeightOnly() {
        ground(Material.GRASS_BLOCK);
        // A step one block up: it is not at the target's height, so it is never picked.
        Block raised = world.getBlockAt(1, 64, 0);
        raised.setType(Material.DIRT);
        world.getBlockAt(1, 63, 0).setType(Material.DIRT);
        List<Block> found = PlowModule.targets(world.getBlockAt(0, 63, 0), 2);
        assertFalse(found.contains(raised));
        // The block next to it is covered, so it is skipped too.
        assertFalse(found.contains(world.getBlockAt(1, 63, 0)));
        assertEquals(24, found.size());
        assertTrue(found.stream().allMatch(block -> block.getY() == 63));
    }

    @Test
    void onlyTillableBlocksWithAirAbove() {
        ground(Material.STONE);
        assertTrue(PlowModule.targets(world.getBlockAt(0, 63, 0), 2).isEmpty());
        world.getBlockAt(0, 63, 0).setType(Material.COARSE_DIRT);
        world.getBlockAt(1, 63, 0).setType(Material.DIRT_PATH);
        assertEquals(2, PlowModule.targets(world.getBlockAt(0, 63, 0), 2).size());
    }
}
