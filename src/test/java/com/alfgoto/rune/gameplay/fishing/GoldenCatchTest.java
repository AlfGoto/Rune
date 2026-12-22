package com.alfgoto.rune.gameplay.fishing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.content.jobs.FishingJobModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.MaterialReward;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.rewards.Drop;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.generator.BlockPopulator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** What the whole plugin does in a Golden Spot: faster bites and better kinds (docs/jobs/fishing/leviathan.md). */
class GoldenCatchTest {

    private static final int ROLLS = 100_000;

    private static final int FISH = 0;
    private static final int USEFUL = 1;
    private static final int RUNES = 2;
    private static final int JUNK = 3;
    private static final int FINDS = 4;
    private static final int BLUEPRINTS = 5;

    private ServerMock server;
    private WorldMock world;
    private PlayerMock player;
    private PlayerMock other;
    private RunePlugin plugin;
    private FishingSpots spots;
    private FishingLoot loot;
    private ItemRegistry items;
    private RuneRegistry runes;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        // As in FishingLootTest: the player joins before the plugin loads, in a world that has populators.
        world = new WorldMock() {
            private final List<BlockPopulator> populators = new ArrayList<>();

            @Override
            public List<BlockPopulator> getPopulators() {
                return populators;
            }
        };
        server.addWorld(world);
        player = server.addPlayer();
        other = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        spots = plugin.context().get(FishingSpots.class);
        loot = plugin.context().get(FishingLoot.class);
        items = plugin.context().get(ItemRegistry.class);
        runes = plugin.context().get(RuneRegistry.class);
        // Finds and rod Blueprints: stand-ins, so that every kind of catch can be counted.
        marker(FishingLoot.Kind.FINDS, Material.FLINT);
        marker(FishingLoot.Kind.BLUEPRINTS, Material.MAP);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private void marker(FishingLoot.Kind kind, Material material) {
        loot.add(kind, new MaterialReward(material, 1, 1, Rarity.COMMON), 1_000_000, Rarity.COMMON);
    }

    /** A pool with a spot on it; returns where its bobber is. */
    private Location spot() {
        for (int x = 1; x <= 7; x++) {
            for (int z = 1; z <= 7; z++) {
                world.getBlockAt(x, 70, z).setType(Material.WATER);
                world.getBlockAt(x, 69, z).setType(Material.WATER);
            }
        }
        world.loadChunk(0, 0);
        return spots.create(player, new Location(world, 4, 70, 4)).orElseThrow().center();
    }

    private int kind(Drop drop) {
        var stack = drop.icon();
        if (runes.of(stack).isPresent()) {
            return RUNES;
        }
        if (items.of(stack).map(RuneItem::id).filter("old_boot"::equals).isPresent()) {
            return JUNK;
        }
        return switch (stack.getType()) {
            case COD, SALMON, PUFFERFISH, TROPICAL_FISH -> FISH;
            case STICK, BONE, STRING, BOWL -> JUNK;
            case FLINT -> FINDS;
            case MAP -> BLUEPRINTS;
            default -> USEFUL;
        };
    }

    /** The percent of the catches of each kind, at this bobber. */
    private double[] shares(Location bobber) {
        Random random = new Random(11);
        UUID fisher = UUID.randomUUID();
        double[] shares = new double[6];
        for (int i = 0; i < ROLLS; i++) {
            var drop = loot.roll(fisher, SpotFamily.OCEAN, 0, bobber, random).orElseThrow();
            shares[kind(drop)] += 100.0 / ROLLS;
        }
        return shares;
    }

    private static void assertShares(double[] shares, double... expected) {
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i], shares[i], 0.5, "kind " + i);
        }
    }

    @Test
    void aNormalSpotKeepsItsOdds() {
        // Out of 100: no Relic below Fishing Level 25.
        assertShares(shares(spot()), 70, 13, 10, 4, 2, 1);
    }

    @Test
    void aGoldenSpotDoublesTheGoodKindsAndHasNoJunk() {
        Location bobber = spot();
        assertTrue(spots.makeGolden(player, bobber, 60));
        assertShares(shares(bobber), 48, 26, 20, 0, 4, 2);
    }

    @Test
    void theRelicKeepsItsOdds() {
        plugin.context().get(JobProgress.class).setJobLevel(player.getUniqueId(), FishingJobModule.FISHING, 25);
        Location bobber = spot();
        long normal = leviathans(bobber);
        spots.makeGolden(player, bobber, 60);
        // 0.05 out of 100.05 in both cases.
        assertTrue(normal > 20, "found " + normal);
        assertEquals(normal, leviathans(bobber), 30);
    }

    private long leviathans(Location bobber) {
        Random random = new Random(3);
        long found = 0;
        for (int i = 0; i < ROLLS; i++) {
            var stack = loot.roll(player.getUniqueId(), SpotFamily.OCEAN, 0, bobber, random)
                    .orElseThrow()
                    .icon();
            if (items.of(stack).map(RuneItem::id).filter("leviathan"::equals).isPresent()) {
                found++;
            }
        }
        return found;
    }

    @Test
    void everyLineInAGoldenSpotBitesTwiceAsFast() {
        Location bobber = spot();
        List<CountingHook> hooks = new ArrayList<>();
        for (PlayerMock fisher : List.of(player, other)) {
            CountingHook hook = new CountingHook(server);
            hook.setLocation(bobber);
            hook.setWaitTime(500);
            fisher.setFishHook(hook);
            hooks.add(hook);
        }
        Heartbeat heartbeat = plugin.context().get(Heartbeat.class);
        spots.makeGolden(player, bobber, 60);
        for (int i = 0; i <= 100; i++) {
            hooks.forEach(hook -> hook.setWaitTime(hook.getWaitTime() - 1));
            heartbeat.tick();
        }
        // 101 ticks: the first one only reads the line.
        hooks.forEach(hook -> assertEquals(500 - 1 - 200, hook.getWaitTime()));
    }
}
