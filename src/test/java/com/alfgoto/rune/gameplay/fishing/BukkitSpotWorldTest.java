package com.alfgoto.rune.gameplay.fishing;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.Material;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.world.WorldMock;

class BukkitSpotWorldTest {

    private WorldMock world;

    @BeforeEach
    void setUp() {
        world = MockBukkit.mock().addSimpleWorld("sea");
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void oceanPlantsCountAsWater() {
        BukkitSpotWorld view = new BukkitSpotWorld(world);
        for (Material type : new Material[] {
            Material.WATER, Material.KELP, Material.KELP_PLANT, Material.SEAGRASS, Material.TALL_SEAGRASS
        }) {
            world.getBlockAt(0, 70, 0).setType(type);
            assertTrue(view.isLiquid(0, 70, 0, Material.WATER), type.name());
            assertFalse(view.isOpen(0, 70, 0), type.name());
        }
        world.getBlockAt(0, 70, 0).setType(Material.ICE);
        assertFalse(view.isLiquid(0, 70, 0, Material.WATER));
        world.getBlockAt(0, 70, 0).setType(Material.AIR);
        assertTrue(view.isOpen(0, 70, 0));
    }

    @Test
    void theSurfaceIsOpenToTheSkyThroughLeaves() {
        BukkitSpotWorld view = new BukkitSpotWorld(world);
        world.getBlockAt(0, 70, 0).setType(Material.WATER);
        assertTrue(view.isSurface(0, 70, 0));
        world.getBlockAt(0, 80, 0).setType(Material.OAK_LEAVES);
        assertTrue(view.isSurface(0, 70, 0));
        world.getBlockAt(0, 90, 0).setType(Material.STONE);
        assertFalse(view.isSurface(0, 70, 0));
    }
}
