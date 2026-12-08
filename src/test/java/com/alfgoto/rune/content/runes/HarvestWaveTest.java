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
import org.bukkit.block.data.Ageable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/** Harvest Wave: the Rune and which crops its scan picks. */
class HarvestWaveTest {

    private ServerMock server;
    private RunePlugin plugin;
    private World world;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        world = server.addSimpleWorld("harvest_wave");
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
    void isALegendaryHoeRuneWithRadiusAndCooldownPerRank() {
        var rune = plugin.context().get(RuneRegistry.class).get("harvest_wave");
        assertEquals(Rarity.LEGENDARY, rune.rarity());
        assertEquals(Set.of(Fit.HOE), rune.fits());
        assertEquals(3, rune.maxRank().getAsInt());
        assertEquals(5, rune.effect().valueAt(1));
        assertEquals(7, rune.effect().valueAt(2));
        assertEquals(9, rune.effect().valueAt(3));
        assertEquals(25, rune.cooldownSeconds(1));
        assertEquals(12.5, rune.cooldownSeconds(3));
    }

    @Test
    void scanTakesMatureCropsInTheRadiusOnly() {
        Block mature = crop(4, 7);
        Block young = crop(3, 2);
        Block far = crop(8, 7);
        List<Block> found = HarvestWaveModule.scan(world.getBlockAt(0, 64, 0), 5, 2, 100);
        assertTrue(found.contains(mature));
        assertFalse(found.contains(young));
        assertFalse(found.contains(far));
    }

    @Test
    void scanStopsAtTheCap() {
        crop(1, 7);
        crop(2, 7);
        crop(3, 7);
        assertEquals(2, HarvestWaveModule.scan(world.getBlockAt(0, 64, 0), 5, 2, 2).size());
    }
}
