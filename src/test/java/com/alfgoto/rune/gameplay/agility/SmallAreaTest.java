package com.alfgoto.rune.gameplay.agility;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.UUID;
import java.util.function.IntFunction;
import org.bukkit.Location;
import org.bukkit.World;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class SmallAreaTest {

    private static final UUID PLAYER = UUID.randomUUID();

    /** 32 blocks, full XP for 5 minutes, 0 after 5 more, remembered 15 minutes, one spot every 5 s. */
    private final SmallArea area = new SmallArea(new SmallArea.Settings(32, 300, 300, 900, 5));

    private ServerMock server;
    private World world;

    /** The fake clock, in seconds. */
    private int seconds;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    /** Lives {@code duration} seconds, one beat per second, and returns the last multiplier. */
    private double live(int duration, IntFunction<Location> where) {
        double multiplier = 1;
        for (int i = 0; i < duration; i++) {
            multiplier = area.multiplier(PLAYER, where.apply(seconds), seconds * 1000L);
            seconds++;
        }
        return multiplier;
    }

    private Location at(double x, double z) {
        return new Location(world, x, 64, z);
    }

    /** Running at 5 blocks/s around a circle of 14 blocks of radius, centred on the origin. */
    private Location circle(int second) {
        double angle = second * 5.0 / 14;
        return at(14 * Math.cos(angle), 14 * Math.sin(angle));
    }

    @Test
    void circlesGiveFullXpForFiveMinutesThenLessThenNothing() {
        assertEquals(1, live(300, this::circle));
        assertEquals(0.5, live(150, this::circle), 0.02);
        assertEquals(0, live(150, this::circle), 1e-6);
        assertEquals(0, live(3600, this::circle), 1e-6);
    }

    @Test
    void xpComesBackOutsideTheArea() {
        live(700, this::circle);
        assertEquals(0, live(5, second -> at(10, 0)), 1e-6); // still the same area
        assertEquals(1, live(5, second -> at(100, 0)));
    }

    @Test
    void comingBackSoonIsStillReducedAndTheAreaIsForgottenLater() {
        live(700, this::circle);
        live(60, second -> at(200, 0));
        assertEquals(0, live(5, this::circle), 1e-6);
        live(900, second -> at(1000 + second * 5.0, 0));
        assertEquals(1, live(5, this::circle));
    }

    @Test
    void aLongStraightTripNeverLosesXp() {
        // One hour at sneaking speed, the slowest way to travel.
        for (int i = 0; i < 3600; i++) {
            assertEquals(1, live(1, second -> at(second * 1.3, 0)));
        }
    }

    @Test
    void anotherWorldIsAnotherArea() {
        live(700, this::circle);
        World nether = server.addSimpleWorld("nether");
        assertEquals(1, live(5, second -> new Location(nether, 0, 64, 0)));
    }
}
