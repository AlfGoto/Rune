package com.alfgoto.rune.gameplay.fishing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Faster bites (docs/services/bite-speed.md). The test plays the game's part: one countdown step per tick. */
class BiteSpeedTest {

    private final BiteSpeed bites = new BiteSpeed();
    private PlayerMock player;
    private CountingHook hook;
    private double speed = 2;

    @BeforeEach
    void setUp() {
        ServerMock server = MockBukkit.mock();
        player = server.addPlayer();
        hook = new CountingHook(server);
        player.setFishHook(hook);
        bites.add(bobber -> speed);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    /** The game takes {@code step} off the running countdown, then our beat runs. */
    private void ticks(int count, int step) {
        for (int i = 0; i < count; i++) {
            if (hook.getTimeUntilBite() > 0) {
                hook.setTimeUntilBite(Math.max(1, hook.getTimeUntilBite() - step));
            } else {
                hook.setWaitTime(Math.max(0, hook.getWaitTime() - step));
            }
            bites.beat(player);
        }
    }

    @Test
    void theWaitGoesTwiceAsFast() {
        hook.setWaitTime(400);
        bites.beat(player);
        ticks(100, 1);
        assertEquals(200, hook.getWaitTime());
    }

    @Test
    void theSwimToTheBobberGoesTwiceAsFast() {
        hook.setTimeUntilBite(80);
        bites.beat(player);
        ticks(30, 1);
        assertEquals(20, hook.getTimeUntilBite());
    }

    @Test
    void aLineAlreadyWaitingSpeedsUpThenGoesBackToNormal() {
        speed = 1;
        hook.setWaitTime(400);
        ticks(50, 1);
        assertEquals(350, hook.getWaitTime());

        speed = 2;
        // The first tick in gold only reads the line: one normal tick, then 50 double ones.
        ticks(51, 1);
        assertEquals(249, hook.getWaitTime());

        speed = 1;
        ticks(49, 1);
        assertEquals(200, hook.getWaitTime());
    }

    @Test
    void itMultipliesWithWhatTheGameAlreadyDoes() {
        hook.setWaitTime(400);
        bites.beat(player);
        ticks(50, 2);
        assertEquals(200, hook.getWaitTime(), "rain: 2 a tick, so 4");
        ticks(50, 0);
        assertEquals(200, hook.getWaitTime(), "under a roof the game may not count at all");
    }

    @Test
    void theGameEndsTheCountdownItself() {
        hook.setWaitTime(4);
        bites.beat(player);
        ticks(2, 1);
        assertEquals(1, hook.getWaitTime());
    }

    @Test
    void duringTheCatchWindowNothingChanges() {
        bites.beat(player);
        ticks(20, 1);
        assertEquals(0, hook.getWaitTime());
        assertEquals(0, hook.getTimeUntilBite());
    }

    @Test
    void aNewCountdownIsNotCutAtOnce() {
        bites.beat(player);
        hook.setWaitTime(300);
        bites.beat(player);
        assertEquals(300, hook.getWaitTime());
    }
}
