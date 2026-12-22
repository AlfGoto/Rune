package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.content.jobs.FishingJobModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Item;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.FishHookMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** The Lava Fishing Rune and the loot of a lava catch (docs/jobs/fishing/lava-fishing.md). */
class LavaFishingRuneTest {

    private RunePlugin plugin;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        ServerMock server = MockBukkit.mock();
        // MockBukkit SKIPS a test on what it lacks: the player joins before the plugin loads (no getVirtualHost for
        // the pack join listener), in a world that has populators (Custom ores).
        WorldMock world = new WorldMock() {
            private final List<BlockPopulator> populators = new ArrayList<>();

            @Override
            public List<BlockPopulator> getPopulators() {
                return populators;
            }
        };
        server.addWorld(world);
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void anEpicRodRuneWithOneRank() {
        Rune rune = plugin.context().get(RuneRegistry.class).find("lava_fishing").orElseThrow();
        assertEquals(Rarity.EPIC, rune.rarity());
        assertEquals(Set.of(Fit.FISHING_ROD), rune.fits());
        assertEquals(Optional.of(FishingJobModule.FISHING), rune.job());
        assertEquals(1, rune.maxRank().orElseThrow());
    }

    @Test
    void theShippedBobberNeverEntersTheLava() {
        double lowest = plugin.getConfig().getDouble("fishing.lava.float-height")
                - plugin.getConfig().getDouble("fishing.lava.bite-dip");
        // 1 is the top of the lava block, and a riding bobber drops 0.03 each tick.
        assertTrue(lowest >= 1.03, "lowest " + lowest);
    }

    @Test
    void aLavaCatchNeverGivesAWaterFish() {
        WorldMock world = (WorldMock) player.getWorld();
        Set<Material> fish = Set.of(Material.COD, Material.SALMON, Material.PUFFERFISH, Material.TROPICAL_FISH);
        Location bobber = new Location(world, 0, 64, 0);
        FishHookMock hook = new FishHookMock((ServerMock) plugin.getServer(), UUID.randomUUID());
        hook.setLocation(bobber);
        // What a bite in a Nether spot writes on the bobber.
        hook.getPersistentDataContainer()
                .set(new NamespacedKey(plugin, "spot_family"), PersistentDataType.STRING, "nether");
        for (int i = 0; i < 300; i++) {
            Item item = world.dropItem(bobber, new ItemStack(Material.ENCHANTED_BOOK));
            plugin.getServer()
                    .getPluginManager()
                    .callEvent(new PlayerFishEvent(player, item, hook, PlayerFishEvent.State.CAUGHT_FISH));
            assertFalse(fish.contains(item.getItemStack().getType()));
        }
    }
}
