package com.alfgoto.rune.content.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.jobs.Catch;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.jobs.JobUnlockSource;
import com.alfgoto.rune.gameplay.jobs.PlannedJobs;
import com.alfgoto.rune.gameplay.jobs.Unlock;
import com.alfgoto.rune.gameplay.jobs.UnlockNode;
import com.alfgoto.rune.text.Rarity;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import org.bukkit.Material;
import org.bukkit.entity.Item;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class FishingJobModuleTest {

    private ServerMock server;
    private RunePlugin plugin;
    private Job fishing;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        // MockBukkit SKIPS a test on what it lacks: it has no getVirtualHost for the pack join listener.
        PlayerJoinEvent.getHandlerList().unregister(plugin);
        fishing = plugin.context().get(JobRegistry.class).registry().get("fishing");
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void fishingIsAPlayableJob() {
        assertEquals(1.0, fishing.accountRate());
        assertTrue(PlannedJobs.IDS.contains(fishing.id())); // its card keeps its place in the Codex
    }

    @Test
    void aCatchNeverDropsACache() {
        PlayerMock player = server.addPlayer();

        // Enough XP for a certain Cache drop on any other Job Action.
        server.getPluginManager().callEvent(JobActionEvent.caught(
                player,
                fishing,
                1_000_000,
                player.getLocation(),
                null,
                new Catch(new ItemStack(Material.COD), Rarity.COMMON, false, "ocean")));

        assertEquals(0, player.getWorld().getEntitiesByClass(Item.class).size());
    }

    @Test
    void aLevelGivesItsMilestoneCacheAndNothingElse() {
        PlayerMock player = server.addPlayer();
        JobProgress progress = plugin.context().get(JobProgress.class);

        progress.addJobXp(player.getUniqueId(), fishing, progress.jobCurve().totalXpForLevel(5));

        assertTrue(Arrays.stream(player.getInventory().getContents()).anyMatch(Objects::nonNull));
        List<UnlockNode> nodes = plugin.context().get(JobUnlockSource.class).of(fishing);
        assertFalse(nodes.isEmpty());
        assertTrue(nodes.stream()
                .flatMap(node -> node.unlocks().stream())
                .allMatch(unlock -> unlock.kind() == Unlock.Kind.CACHE));
    }
}
