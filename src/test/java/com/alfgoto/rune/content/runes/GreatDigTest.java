package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.event.Listener;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/** Great Dig: radius and cooldown per Rank, shovel only, only shovel blocks are in the sphere. */
class GreatDigTest {

    private ServerMock server;
    private RunePlugin plugin;
    private RuneRegistry runes;
    private World world;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        world = server.addSimpleWorld("great_dig");
        runes = plugin.context().get(RuneRegistry.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void theRuneIsLegendaryActiveShovelOnlyWithRadiusAndCooldownPerRank() {
        var rune = runes.get("great_dig");
        assertEquals(Rarity.LEGENDARY, rune.item().rarity());
        assertEquals(Set.of(Fit.SHOVEL), rune.fits());
        assertTrue(rune.isActive());
        assertEquals(3, rune.maxRank().getAsInt());
        assertEquals(2, rune.effect().valueAt(1));
        assertEquals(3, rune.effect().valueAt(2));
        assertEquals(4, rune.effect().valueAt(3));
        assertEquals(45, rune.cooldownSeconds(1));
        assertEquals(30, rune.cooldownSeconds(2));
        assertEquals(15, rune.cooldownSeconds(3));
    }

    @Test
    void theSphereHasTheRightRadius() {
        for (int x = -5; x <= 5; x++) {
            for (int y = 5; y <= 15; y++) {
                for (int z = -5; z <= 5; z++) {
                    world.getBlockAt(x, y, z).setType(Material.DIRT);
                }
            }
        }
        Block center = world.getBlockAt(0, 10, 0);
        // Blocks with x²+y²+z² <= r²: 33 (r=2), 123 (r=3), 257 (r=4).
        assertEquals(33, GreatDigModule.sphere(center, 2).size());
        assertEquals(123, GreatDigModule.sphere(center, 3).size());
        assertEquals(257, GreatDigModule.sphere(center, 4).size());
        assertEquals(center, GreatDigModule.sphere(center, 2).get(0));
        assertFalse(GreatDigModule.sphere(center, 2).contains(world.getBlockAt(2, 11, 0)));
    }

    @Test
    void greatDigFiresTheEffectUsedEventOnceWithItsCenterAndRadius() {
        var player = server.addPlayer();
        var seen = new ArrayList<EffectUsedEvent>();
        server.getPluginManager()
                .registerEvents(
                        new Listener() {
                            @org.bukkit.event.EventHandler
                            public void on(EffectUsedEvent event) {
                                seen.add(event);
                            }
                        },
                        plugin);
        Block center = world.getBlockAt(0, 10, 0);
        center.setType(Material.DIRT);

        GreatDigModule.announce(player, center, 3);

        assertEquals(1, seen.size());
        assertEquals("great_dig", seen.get(0).effectId());
        assertEquals(player, seen.get(0).player());
        assertEquals(3, seen.get(0).radius());
        assertEquals(List.of(center), seen.get(0).blocks());
        assertEquals(0.5, seen.get(0).center().getX());
    }

    @Test
    void onlyShovelBlocksAreDug() {
        for (int x = -2; x <= 2; x++) {
            world.getBlockAt(x, 10, 0).setType(Material.DIRT);
        }
        world.getBlockAt(1, 10, 0).setType(Material.STONE);
        world.getBlockAt(-1, 10, 0).setType(Material.BEDROCK);
        var blocks = GreatDigModule.sphere(world.getBlockAt(0, 10, 0), 2);
        assertFalse(blocks.contains(world.getBlockAt(1, 10, 0)));
        assertFalse(blocks.contains(world.getBlockAt(-1, 10, 0)));
        assertTrue(blocks.contains(world.getBlockAt(2, 10, 0)));
        assertEquals(3, blocks.size());
    }
}
