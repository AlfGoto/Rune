package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.config.StructureLootConfig;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.HeldTraits;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import java.util.List;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/** The Tidecarver Relic: radius-2 sphere, no underwater penalty, found in ocean ruin chests. */
class TidecarverTest {

    private ServerMock server;
    private RunePlugin plugin;
    private World world;
    private ItemRegistry items;
    private ToolLoadout loadout;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        world = server.addSimpleWorld("tidecarver");
        items = plugin.context().get(ItemRegistry.class);
        loadout = plugin.context().get(ToolLoadout.class);
        server.getScheduler().performOneTick();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void isALegendaryShovelWithASphereAndNoWaterPenalty() {
        ItemStack tidecarver = items.create(items.get("tidecarver"), 1);
        assertEquals(Rarity.LEGENDARY, items.get("tidecarver").rarity());
        var sources = loadout.sources(tidecarver, server.addPlayer());
        assertEquals(2, Stacking.total(SphereDigListener.EFFECT_ID, sources));
        assertEquals(1, Stacking.total(HeldTraits.NO_WATER_PENALTY, sources));
    }

    @Test
    void sphereOfRadiusTwoHasThirtyTwoBlocksAroundTheOrigin() {
        Block origin = world.getBlockAt(0, 64, 0);
        List<Block> sphere = SphereDigListener.sphere(origin, 2, block -> true);
        // 33 blocks within radius 2, 32 without the centre.
        assertEquals(32, sphere.size());
        assertTrue(sphere.stream().noneMatch(origin::equals));
        assertTrue(sphere.contains(world.getBlockAt(2, 64, 0)));
        assertTrue(sphere.stream().noneMatch(block -> block.equals(world.getBlockAt(2, 66, 2))));
    }

    @Test
    void isFoundInOceanRuinChestsAtExcavation25() {
        var config = StructureLootConfig.defaults();
        assertTrue(config.entries().stream().anyMatch(e -> e.id().equals("tidecarver")
                && e.table().equals("minecraft:chests/underwater_ruin_small")
                && e.job().equals("excavation")
                && e.minLevel() == 25));
        assertTrue(config.entries().stream().anyMatch(e -> e.id().equals("tidecarver")
                && e.table().equals("minecraft:chests/underwater_ruin_big")));
        assertTrue(config.entries().stream().anyMatch(e -> e.id().equals("tidecarver")
                && e.table().equals("rune:quests/excavation")));
    }
}
