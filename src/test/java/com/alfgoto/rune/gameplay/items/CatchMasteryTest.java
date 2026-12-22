package com.alfgoto.rune.gameplay.items;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.foundations.config.ToolConfig;
import com.alfgoto.rune.gameplay.jobs.Catch;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.text.Rarity;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Rod Mastery: catches raise the count of the rod that made them (docs/jobs/fishing/rod-mastery.md). */
class CatchMasteryTest {

    private ServerMock server;
    private PlayerMock player;
    private ToolMastery mastery;
    private final Job fishing = Job.builder("fishing").build();
    private ItemStack rod;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        server.addSimpleWorld("w");
        player = server.addPlayer();
        Plugin plugin = MockBukkit.createMockPlugin();
        ToolConfig config = ToolConfig.defaults();
        ItemRegistry registry = new ItemRegistry(plugin, config);
        mastery = new ToolMastery(plugin, registry, config);
        registry.register(RuneItem.tool(
                "m_rod", Rarity.COMMON, ToolKind.FISHING_ROD, "test_rune", new ToolSpec(0, null, 6, 2, 12, null)));
        server.getPluginManager().registerEvents(new CatchMasteryListener(mastery), plugin);
        player.getInventory().setItemInMainHand(registry.create(registry.get("m_rod"), 1));
        rod = player.getInventory().getItemInMainHand();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private void fish(ItemStack with, boolean junk) {
        Catch caught = new Catch(new ItemStack(Material.COD), Rarity.COMMON, junk, "ocean");
        Location bobber = new Location(player.getWorld(), 0, 64, 0);
        server.getPluginManager().callEvent(JobActionEvent.caught(player, fishing, 8, bobber, with, caught));
    }

    private int capacity() {
        return mastery.status(rod).orElseThrow().capacity();
    }

    @Test
    void everyCatchCountsOnTheRodJunkToo() {
        fish(rod, false);
        fish(rod, true);
        assertEquals(2, mastery.progress(rod), 1e-9);
    }

    @Test
    void twoHundredCatchesGiveOneCapacityUpToTheCap() {
        assertEquals(12, capacity());
        mastery.add(rod, 199);
        assertEquals(12, capacity());
        fish(rod, false);
        assertEquals(13, capacity());

        // +75% of 12 = +9, then the count stops.
        mastery.add(rod, 9 * 200 - 200);
        assertEquals(21, capacity());
        fish(rod, false);
        assertEquals(1800, mastery.progress(rod), 1e-9);
        assertEquals(21, capacity());
    }

    @Test
    void aVanillaRodHasNoMastery() {
        ItemStack vanilla = new ItemStack(Material.FISHING_ROD);
        fish(vanilla, false);
        assertEquals(0, mastery.progress(vanilla), 1e-9);
    }
}
