package com.alfgoto.rune.gameplay.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/** The pipeline of docs/services/activations.md, without any Rune. */
class ActivationsTest {

    private final AtomicLong now = new AtomicLong(1_000_000);
    private final List<List<ActivationListener.Outcome>> messages = new ArrayList<>();
    private final AtomicInteger echoes = new AtomicInteger();
    private ServerMock server;
    private CooldownService cooldowns;
    private Activations activations;
    private Player player;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        player = server.addPlayer();
        cooldowns = new CooldownService(p -> 50, now::get);
        activations = new Activations(cooldowns);
        activations.addListener((p, outcomes) -> messages.add(outcomes));
        // A player with Echo: the echo is played at once by the test.
        activations.echoWith(new Echoes(p -> true, 1));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private Activation use(String key, double cooldown, boolean fires, AtomicInteger counter) {
        return Activation.of(key, Component.text(key), cooldown, () -> {
            counter.incrementAndGet();
            return fires;
        });
    }

    @Test
    void aRechargingUseIsSkippedAndTheOthersStillFire() {
        AtomicInteger a = new AtomicInteger();
        AtomicInteger b = new AtomicInteger();
        activations.use(player, use("a", 10, true, a));
        activations.use(player, List.of(use("a", 10, true, a), use("b", 10, true, b)));
        assertEquals(1, a.get());
        assertEquals(1, b.get());
        List<ActivationListener.Outcome> second = messages.get(1);
        assertTrue(second.get(0).recharging());
        assertEquals(5.0, second.get(0).seconds());
    }

    @Test
    void nothingDoneMeansNoCooldownAndNoMessage() {
        AtomicInteger a = new AtomicInteger();
        activations.use(player, use("a", 10, false, a));
        assertEquals(0, cooldowns.remaining(player.getUniqueId(), "a"));
        assertTrue(messages.isEmpty());
    }

    @Test
    void aUseWithoutCooldownFiresEveryTime() {
        AtomicInteger a = new AtomicInteger();
        activations.use(player, use("jump", 0, true, a));
        activations.use(player, use("jump", 0, true, a));
        assertEquals(2, a.get());
        assertEquals(0, cooldowns.remaining(player.getUniqueId(), "jump"));
    }

    @Test
    void theEchoIsFreeAndNeverPaysAgain() {
        AtomicInteger runs = new AtomicInteger();
        AtomicInteger again = new AtomicInteger();
        Activation use = use("e", 10, true, runs).withAgain(() -> {
            again.incrementAndGet();
            return true;
        });
        AtomicInteger started = new AtomicInteger();
        CooldownService counting = new CooldownService(p -> {
            started.incrementAndGet();
            return 0;
        });
        Echoes echo = new Echoes(p -> true, 1);
        Activations counted = new Activations(counting);
        counted.echoWith(echo);
        counted.use(player, use);
        echo.tick(player);
        assertEquals(1, runs.get());
        assertEquals(1, again.get());
        assertEquals(1, started.get());
    }

    @Test
    void aUseThatTurnsOffARunningEffectGetsNoEcho() {
        AtomicInteger again = new AtomicInteger();
        Echoes echo = new Echoes(p -> true, 1);
        Activations counted = new Activations(cooldowns);
        counted.echoWith(echo);
        Activation off = Activation.of("t", Component.text("t"), 0, () -> true)
                .withStillRunning(() -> true)
                .withAgain(() -> {
                    again.incrementAndGet();
                    return true;
                });
        counted.use(player, off);
        echo.tick(player);
        assertEquals(0, again.get());
    }

    @Test
    void theFloorHoldsEvenWithRecharge() {
        AtomicInteger n = new AtomicInteger();
        // Recharge 50%: 6 s would be 3 s, the floor keeps 4 s.
        activations.use(player, use("dash", 6, true, n).withFloor(4));
        assertEquals(4.0, messages.get(0).get(0).seconds());
    }

    @Test
    void aQuietUseShowsNoUsedMessageButStillShowsRecharging() {
        AtomicInteger n = new AtomicInteger();
        activations.use(player, use("dash", 10, true, n).asQuiet());
        assertTrue(messages.isEmpty());
        assertTrue(cooldowns.remaining(player.getUniqueId(), "dash") > 0);
        activations.use(player, use("dash", 10, true, n).asQuiet());
        assertEquals(1, n.get());
        assertTrue(messages.get(0).get(0).recharging());
    }

    @Test
    void severalUsesInOneInputGiveOneMessage() {
        AtomicInteger n = new AtomicInteger();
        activations.use(player, List.of(use("a", 10, true, n), use("b", 10, true, n), use("c", 10, true, n)));
        assertEquals(1, messages.size());
        assertEquals(3, messages.get(0).size());
    }

    @Test
    void anEffectThatLastsStartsItsCooldownFromTheRealEnd() {
        // Every way to end calls the same method: second click, time over, death, quit, world change, sword taken back.
        activations.ended(player, "turret", 10);
        assertEquals(5.0, cooldowns.remaining(player.getUniqueId(), "turret"), 1e-9);
        now.addAndGet(3_000);
        assertEquals(2.0, cooldowns.remaining(player.getUniqueId(), "turret"), 1e-9);
    }
}
