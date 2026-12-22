package com.alfgoto.rune.gameplay.agility;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.jobs.MovementMode;
import com.alfgoto.rune.gameplay.jobs.PlannedJobs;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.GameMode;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class AgilityModuleTest {

    private ServerMock server;
    private RunePlugin plugin;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        // MockBukkit SKIPS a test on what it lacks: it has no getVirtualHost for the pack join listener.
        PlayerJoinEvent.getHandlerList().unregister(plugin);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void agilityIsAPlayableJobWithHalfTheAccountRate() {
        Job agility = plugin.context().get(JobRegistry.class).registry().get("agility");
        assertEquals(0.5, agility.accountRate());
        assertTrue(PlannedJobs.IDS.contains(agility.id())); // its card keeps its place in the Codex
    }

    @Test
    void movedBlocksGiveXpAndAMovementJobAction() {
        List<JobActionEvent> actions = new ArrayList<>();
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void onAction(JobActionEvent event) {
                actions.add(event);
            }
        }, plugin);
        PlayerMock player = server.addPlayer();
        JobRegistry jobs = plugin.context().get(JobRegistry.class);
        JobProgress progress = plugin.context().get(JobProgress.class);

        AgilityModule.reward(
                jobs,
                progress,
                MovementSettings.read(plugin.getConfig()),
                player,
                new MovementTracker.Moved(MovementMode.SWIM, 10),
                1);

        assertEquals(1, progress.jobXp(player.getUniqueId(), jobs.registry().get("agility")), 1e-6);
        assertEquals(0.5, progress.accountXp(player.getUniqueId()), 1e-6);
        assertEquals(1, actions.size());
        assertEquals(MovementMode.SWIM, actions.getFirst().movementMode());
        assertEquals(10, actions.getFirst().distance());
        assertTrue(actions.getFirst().fullXp());
    }

    @Test
    void reducedXpIsNotFullAndZeroXpFiresNothing() {
        List<JobActionEvent> actions = new ArrayList<>();
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void onAction(JobActionEvent event) {
                actions.add(event);
            }
        }, plugin);
        PlayerMock player = server.addPlayer();
        JobRegistry jobs = plugin.context().get(JobRegistry.class);
        JobProgress progress = plugin.context().get(JobProgress.class);
        MovementSettings settings = MovementSettings.read(plugin.getConfig());
        MovementTracker.Moved moved = new MovementTracker.Moved(MovementMode.WALK, 10);

        AgilityModule.reward(jobs, progress, settings, player, moved, 0.5);
        AgilityModule.reward(jobs, progress, settings, player, moved, 0);

        assertEquals(0.5, progress.jobXp(player.getUniqueId(), jobs.registry().get("agility")), 1e-6);
        assertEquals(1, actions.size());
        assertFalse(actions.getFirst().fullXp());
    }

    @Test
    void movementNeverDropsACacheOnTheGround() {
        PlayerMock player = server.addPlayer();
        Job agility = plugin.context().get(JobRegistry.class).registry().get("agility");

        // Enough XP for a certain Cache drop on any other Job Action.
        server.getPluginManager().callEvent(JobActionEvent.movement(
                player, agility, 1_000_000, player.getLocation(), MovementMode.WALK, 10, true));

        assertEquals(0, player.getWorld().getEntitiesByClass(Item.class).size());
    }

    @Test
    void creativeAndSpectatorEarnNothing() {
        PlayerMock player = server.addPlayer();
        player.setGameMode(GameMode.CREATIVE);
        assertNull(MovementSample.of(player));
        player.setGameMode(GameMode.SPECTATOR);
        assertNull(MovementSample.of(player));
    }
}
