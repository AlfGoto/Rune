package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.blocktracking.CropGrowth;
import com.alfgoto.rune.foundations.customblocks.CustomBlocks;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.text.Rarity;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/** Bloom: the Rune, which crops it picks, and the bone-meal tag on what it grows. */
class BloomTest {

    private ServerMock server;
    private RunePlugin plugin;
    private World world;
    private BlockTracker tracker;
    private CustomBlocks custom;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        world = server.addSimpleWorld("bloom");
        tracker = plugin.context().get(BlockTracker.class);
        custom = plugin.context().get(CustomBlocks.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private Block crop(int x, int age) {
        Block block = world.getBlockAt(x, 64, 0);
        block.setType(Material.WHEAT);
        Ageable data = (Ageable) block.getBlockData();
        data.setAge(age);
        block.setBlockData(data);
        return block;
    }

    @Test
    void bloomIsAnEpicHoeRuneWithCooldownPerRank() {
        var bloom = plugin.context().get(RuneRegistry.class).get("bloom");
        assertEquals(Rarity.EPIC, bloom.rarity());
        assertEquals(java.util.Set.of(Fit.HOE), bloom.fits());
        assertEquals(3, bloom.maxRank().getAsInt());
        assertEquals(3, bloom.effect().valueAt(1));
        assertEquals(5, bloom.effect().valueAt(2));
        assertEquals(7, bloom.effect().valueAt(3));
        assertEquals(60, bloom.cooldownSeconds(1));
        assertEquals(30, bloom.cooldownSeconds(3));
    }

    @Test
    void anAgeCropGrowsOneStageAndIsTaggedLikeBoneMeal() {
        Block wheat = crop(1, 3);
        assertTrue(BloomModule.canGrow(wheat, 3, custom));
        BloomModule.grow(tracker, wheat);
        assertEquals(4, ((Ageable) wheat.getBlockData()).getAge());
        assertTrue(CropGrowth.isBoosted(tracker, wheat));
    }

    @Test
    void aFullyGrownCropIsLeftAlone() {
        Block wheat = crop(1, 7);
        assertFalse(BloomModule.canGrow(wheat, 3, custom));
    }

    @Test
    void scanFindsCropsInTheRadiusOnly() {
        Block near = crop(2, 0);
        Block far = crop(6, 0);
        List<Block> found = BloomModule.scan(world.getBlockAt(0, 64, 0), 3, 2, 100, 3, custom);
        assertTrue(found.contains(near));
        assertFalse(found.contains(far));
    }

    @Test
    void aGoldenCarrotIsSkipped() {
        Block carrot = world.getBlockAt(1, 64, 0);
        custom.place(carrot, custom.find("golden_carrot").orElseThrow());
        assertFalse(BloomModule.canGrow(carrot, 3, custom));
        assertTrue(BloomModule.scan(world.getBlockAt(0, 64, 0), 3, 2, 100, 3, custom).isEmpty());
    }

    @Test
    void caneGrowsOneBlockUpToThreeAndIsTagged() {
        world.getBlockAt(0, 63, 5).setType(Material.SAND);
        Block base = world.getBlockAt(0, 64, 5);
        base.setType(Material.SUGAR_CANE);
        assertTrue(BloomModule.canGrow(base, 3, custom));
        BloomModule.grow(tracker, base);
        Block second = world.getBlockAt(0, 65, 5);
        assertEquals(Material.SUGAR_CANE, second.getType());
        assertTrue(CropGrowth.isBoosted(tracker, second));
        assertFalse(BloomModule.canGrow(base, 3, custom));
        BloomModule.grow(tracker, second);
        Block third = world.getBlockAt(0, 66, 5);
        assertEquals(Material.SUGAR_CANE, third.getType());
        assertFalse(BloomModule.canGrow(third, 3, custom));
    }
}
