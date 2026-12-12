package com.alfgoto.rune.gameplay.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/** The Heartbeat: phases spread subscribers over a cycle (the Zap case, D19). */
class HeartbeatTest {

    private ServerMock server;
    private Heartbeat heartbeat;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        server.addPlayer();
        heartbeat = new Heartbeat(server::getOnlinePlayers, null);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void fourSubscribersWithPhasesRunFiveTicksApart() {
        List<Integer> fired = new ArrayList<>();
        int[] now = {0};
        for (int phase : new int[] {0, 5, 10, 15}) {
            heartbeat.every(20, phase, (p, effects) -> fired.add(now[0]));
        }
        for (now[0] = 1; now[0] <= 40; now[0]++) {
            heartbeat.tick();
        }
        assertEquals(List.of(5, 10, 15, 20, 25, 30, 35, 40), fired);
    }

    @Test
    void everyTwoTicksRunsOnEvenTicksForEachPlayer() {
        server.addPlayer();
        int[] runs = {0};
        heartbeat.every(2, (p, effects) -> runs[0]++);
        for (int i = 0; i < 10; i++) {
            heartbeat.tick();
        }
        assertEquals(5 * 2, runs[0]);
    }

    @Test
    void aThrowingBeatDoesNotStopTheNextOne() {
        int[] runs = {0};
        heartbeat.every(1, (p, effects) -> {
            throw new IllegalStateException("boom");
        });
        heartbeat.every(1, (p, effects) -> runs[0]++);
        heartbeat.tick();
        assertEquals(1, runs[0]);
    }

    @Test
    void rejectsAnEmptyPeriod() {
        assertThrows(IllegalArgumentException.class, () -> heartbeat.every(0, (p, effects) -> {}));
    }
}
