package com.alfgoto.rune.gameplay.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.gameplay.bloodprice.BloodPrice;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/** Blood Price on every active effect that has a cooldown: Dash, Relics, lasting effects. Free ones stay free. */
class BloodPriceEffectsTest {

    private ServerMock server;
    private CooldownService cooldowns;
    private Activations activations;
    private final AtomicLong now = new AtomicLong(1_000_000);
    private final AtomicInteger ran = new AtomicInteger();

    private Activation effect(String key, double cooldown) {
        return Activation.of(key, Component.text(key), cooldown, () -> {
            ran.incrementAndGet();
            return true;
        });
    }

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        cooldowns = new CooldownService(player -> 0, now::get);
        activations = new Activations(cooldowns);
        activations.priceWith(new BloodPrice(player -> true, 6, 0.5, cooldowns));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void dashPaysAndHasNoCooldownNotEvenItsFloor() {
        Player player = server.addPlayer();
        Activation dash = effect("dash", 4).withFloor(4).asQuiet();

        activations.use(player, dash);
        now.addAndGet(500);
        activations.use(player, dash);

        assertEquals(2, ran.get());
        assertEquals(8, player.getHealth());
        assertEquals(0, cooldowns.remaining(player.getUniqueId(), "dash"));
    }

    @Test
    void aRelicPaysAndHasNoCooldown() {
        Player player = server.addPlayer();

        activations.use(player, effect("harvest_moon", 30));
        now.addAndGet(500);
        activations.use(player, effect("harvest_moon", 30));

        assertEquals(2, ran.get());
        assertEquals(8, player.getHealth());
    }

    @Test
    void aRuneAndARelicOnOneInputPayOnce() {
        Player player = server.addPlayer();

        activations.use(player, List.of(effect("rune", 10), effect("relic", 30)));

        assertEquals(2, ran.get());
        assertEquals(14, player.getHealth());
    }

    @Test
    void freeEffectsStayFreeEvenWithThreeHeartsOrLessAndInsideTheGap() {
        Player player = server.addPlayer();
        player.setHealth(6);

        activations.use(player, effect("charged_jump", 0));
        activations.use(player, effect("ground_slam", 0));

        assertEquals(2, ran.get());
        assertEquals(6, player.getHealth());
    }

    @Test
    void freeEffectsWorkInsideTheGap() {
        Player player = server.addPlayer();
        activations.use(player, effect("paid", 10));

        activations.use(player, effect("take_off", 0));

        assertEquals(2, ran.get());
        assertEquals(14, player.getHealth());
    }

    @Test
    void aFreeEffectNextToAPaidOneStillFiresWhenThePaidOneIsRefused() {
        Player player = server.addPlayer();
        player.setHealth(6);

        activations.use(player, List.of(effect("paid", 10), effect("boomerang", 0)));

        assertEquals(1, ran.get());
        assertEquals(6, player.getHealth());
    }

    @Test
    void neverFiresWithThreeHeartsOrLess() {
        Player player = server.addPlayer();
        player.setHealth(6);

        activations.use(player, effect("dash", 4));
        activations.use(player, effect("relic", 30));

        assertEquals(0, ran.get());
        assertEquals(6, player.getHealth());
    }

    @Test
    void anEffectThatLastsCostsHeartsAtItsStartAndStartsNoCooldownAtItsEnd() {
        Player player = server.addPlayer();
        AtomicBoolean running = new AtomicBoolean();
        Activation turret = Activation.of("turret", Component.text("turret"), 0, () -> {
                    running.set(!running.get());
                    ran.incrementAndGet();
                    return true;
                })
                .withStillRunning(running::get)
                .withCooldownAtEnd();

        activations.use(player, turret);
        assertTrue(running.get());
        assertEquals(14, player.getHealth());

        activations.ended(player, "turret", 5);
        assertEquals(0, cooldowns.remaining(player.getUniqueId(), "turret"));
    }

    @Test
    void turningOffAnEffectThatLastsIsFreeEvenWithThreeHeartsOrLess() {
        Player player = server.addPlayer();
        AtomicBoolean running = new AtomicBoolean(true);
        player.setHealth(6);
        Activation sword = Activation.of("flying_sword", Component.text("sword"), 0, () -> {
                    running.set(false);
                    return true;
                })
                .withStillRunning(running::get)
                .withCooldownAtEnd();

        activations.use(player, sword);

        assertEquals(false, running.get());
        assertEquals(6, player.getHealth());
    }

    @Test
    void withoutBloodPriceTheEndStillStartsTheCooldown() {
        Player player = server.addPlayer();
        activations.priceWith(ClickPrice.NONE);

        activations.ended(player, "turret", 5);

        assertTrue(cooldowns.remaining(player.getUniqueId(), "turret") > 0);
    }
}
