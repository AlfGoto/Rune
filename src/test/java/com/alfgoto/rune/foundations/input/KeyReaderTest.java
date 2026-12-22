package com.alfgoto.rune.foundations.input;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.foundations.input.JumpPressEvent.Where;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.bukkit.Input;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.player.PlayerInputEvent;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class KeyReaderTest {

    /** The keys held: W A S D, Space (J), sneak (C). */
    private record Keys(String held) implements Input {
        @Override
        public boolean isForward() {
            return held.contains("W");
        }

        @Override
        public boolean isBackward() {
            return held.contains("S");
        }

        @Override
        public boolean isLeft() {
            return held.contains("A");
        }

        @Override
        public boolean isRight() {
            return held.contains("D");
        }

        @Override
        public boolean isJump() {
            return held.contains("J");
        }

        @Override
        public boolean isSneak() {
            return held.contains("C");
        }

        @Override
        public boolean isSprint() {
            return false;
        }
    }

    private final AtomicLong now = new AtomicLong(1_000_000);
    private final List<DoubleTapEvent> taps = new ArrayList<>();
    private final List<JumpPressEvent> jumps = new ArrayList<>();
    private KeyReader reader;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        ServerMock server = MockBukkit.mock();
        player = server.addPlayer();
        reader = new KeyReader(300, now::get);
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void onTap(DoubleTapEvent event) {
                taps.add(event);
            }

            @EventHandler
            public void onJump(JumpPressEvent event) {
                jumps.add(event);
            }
        }, MockBukkit.createMockPlugin());
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    /** Waits {@code millis}, then the keys held become {@code keys}. */
    private void after(long millis, String keys) {
        now.addAndGet(millis);
        reader.onInput(new PlayerInputEvent(player, new Keys(keys)));
    }

    private List<Direction> directions() {
        return taps.stream().map(DoubleTapEvent::direction).toList();
    }

    @Test
    void aQuickDoublePressOfEachDirectionIsADoubleTap() {
        for (String key : List.of("W", "S", "A", "D")) {
            after(1000, key);
            after(100, "");
            after(100, key);
            after(100, "");
        }
        assertEquals(List.of(Direction.FORWARD, Direction.BACK, Direction.LEFT, Direction.RIGHT), directions());
    }

    @Test
    void aSlowDoublePressIsNotOne() {
        after(0, "A");
        after(100, "");
        after(250, "A"); // 350 ms after the first press
        assertTrue(taps.isEmpty());
    }

    @Test
    void holdingAKeyOrPressingAnotherOneInBetweenIsNotOne() {
        after(0, "A");
        after(50, "AC"); // still held: not a second press
        after(50, "");
        after(50, "D");
        after(50, "");
        after(50, "A"); // left, right, left: strafing
        assertTrue(taps.isEmpty());
    }

    @Test
    void aThirdPressStartsOver() {
        after(0, "A");
        after(50, "");
        after(50, "A");
        after(50, "");
        after(50, "A");
        assertEquals(List.of(Direction.LEFT), directions());
    }

    @Test
    void aDoubleTapWorksWhileAnotherKeyIsHeldAndSaysIfSneaking() {
        after(0, "W");
        after(500, "WA");
        after(50, "W");
        after(50, "WA");
        assertEquals(List.of(Direction.LEFT), directions());
        assertEquals(false, taps.get(0).sneaking());

        after(1000, "C");
        after(50, "CS");
        after(50, "C");
        after(50, "CS");
        assertTrue(taps.get(1).sneaking());
    }

    @Test
    void spaceSaysWhereAndHowLongSneakWasHeld() {
        player.setOnGround(true);
        after(0, "C");
        assertEquals(0, reader.sneakSeconds(player), 1e-9);
        after(1500, "CJ");
        after(100, "CJ"); // held: one press
        assertEquals(1, jumps.size());
        assertEquals(Where.GROUND, jumps.get(0).where());
        assertEquals(1.5, jumps.get(0).sneakSeconds(), 1e-9);
        assertEquals(1.6, reader.sneakSeconds(player), 1e-9);

        after(100, "");
        assertEquals(0, reader.sneakSeconds(player), 1e-9);
        player.setOnGround(false);
        after(100, "J");
        assertEquals(Where.AIR, jumps.get(1).where());

        after(100, "");
        player.setGliding(true);
        after(100, "J");
        assertEquals(Where.GLIDING, jumps.get(2).where());

        after(100, "");
        player.setGliding(false);
        player.getWorld().spawn(player.getLocation(), org.bukkit.entity.boat.OakBoat.class).addPassenger(player);
        after(100, "J");
        assertEquals(Where.BOAT, jumps.get(3).where());
    }

    @Test
    void thePressThatOpensTheWingsIsNotAPressWhileGliding() {
        reader.onGlide(new EntityToggleGlideEvent(player, true));
        player.setGliding(true);
        after(0, "J");
        assertEquals(Where.AIR, jumps.get(0).where());

        after(100, "");
        player.setTicksLived(player.getTicksLived() + 5);
        after(100, "J");
        assertEquals(Where.GLIDING, jumps.get(1).where());
    }

    @Test
    void theHeadingFollowsTheYaw() {
        // Yaw 0 looks south (+Z): left is east (+X).
        assertVector(new Vector(0, 0, 1), Direction.FORWARD.heading(0));
        assertVector(new Vector(0, 0, -1), Direction.BACK.heading(0));
        assertVector(new Vector(1, 0, 0), Direction.LEFT.heading(0));
        assertVector(new Vector(-1, 0, 0), Direction.RIGHT.heading(0));
        // Yaw 90 looks west.
        assertVector(new Vector(-1, 0, 0), Direction.FORWARD.heading(90));
        assertVector(new Vector(0, 0, 1), Direction.LEFT.heading(90));
    }

    private static void assertVector(Vector expected, Vector actual) {
        assertEquals(expected.getX(), actual.getX(), 1e-9);
        assertEquals(expected.getY(), actual.getY(), 1e-9);
        assertEquals(expected.getZ(), actual.getZ(), 1e-9);
    }
}
