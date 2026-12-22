package com.alfgoto.rune.visuals.feedback;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.title.Title;
import org.bukkit.event.player.PlayerJoinEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class XpFeedbackTest {

    /** Keeps the last Adventure title (MockBukkit drops it) and sound. */
    private static final class FeedbackPlayer extends PlayerMock {

        private Title shownTitle;
        private Sound playedSound;

        FeedbackPlayer(ServerMock server) {
            super(server, "Walker");
        }

        @Override
        public void showTitle(Title title) {
            shownTitle = title;
        }

        @Override
        public void playSound(Sound sound) {
            playedSound = sound;
        }
    }

    private RunePlugin plugin;
    private FeedbackPlayer player;
    private JobProgress progress;

    @BeforeEach
    void setUp() {
        ServerMock server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        // MockBukkit SKIPS a test on what it lacks: it has no getVirtualHost for the pack join listener.
        PlayerJoinEvent.getHandlerList().unregister(plugin);
        player = new FeedbackPlayer(server);
        server.addPlayer(player);
        progress = plugin.context().get(JobProgress.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private Job job(String id) {
        return plugin.context().get(JobRegistry.class).registry().get(id);
    }

    @Test
    void anAgilityGainSendsNoActionBarLine() {
        progress.addJobXp(player.getUniqueId(), job("agility"), 1);

        assertNull(player.nextActionBar());
    }

    @Test
    void aMiningGainSendsAnActionBarLine() {
        progress.addJobXp(player.getUniqueId(), job("mining"), 1);

        assertNotNull(player.nextActionBar());
    }

    @Test
    void anAgilityLevelUpStillShowsItsTitleAndSound() {
        progress.addJobXp(player.getUniqueId(), job("agility"), progress.jobCurve().totalXpForLevel(2));

        assertNotNull(player.shownTitle);
        assertEquals(Key.key("minecraft", "entity.player.levelup"), player.playedSound.name());
        assertNull(player.nextActionBar());
    }
}
