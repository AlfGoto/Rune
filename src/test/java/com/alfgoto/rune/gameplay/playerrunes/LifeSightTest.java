package com.alfgoto.rune.gameplay.playerrunes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.GameMode;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Which targets get a Life Sight line, and the text of the line. */
class LifeSightTest {

    private ServerMock server;
    private PlayerMock wearer;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        wearer = server.addPlayer();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void hostileMobsGetALine() {
        var zombie = wearer.getWorld().spawnEntity(wearer.getLocation(), EntityType.ZOMBIE);
        assertTrue(LifeSight.showsBar(zombie, wearer));
    }

    @Test
    void animalsAndVillagersGetNothing() {
        assertFalse(LifeSight.showsBar(wearer.getWorld().spawnEntity(wearer.getLocation(), EntityType.COW), wearer));
        assertFalse(LifeSight.showsBar(wearer.getWorld().spawnEntity(wearer.getLocation(), EntityType.VILLAGER), wearer));
    }

    @Test
    void otherPlayersGetALineButNotTheWearerOrSpectators() {
        Player other = server.addPlayer();
        assertTrue(LifeSight.showsBar(other, wearer));
        assertFalse(LifeSight.showsBar(wearer, wearer));
        other.setGameMode(GameMode.SPECTATOR);
        assertFalse(LifeSight.showsBar(other, wearer));
    }

    @Test
    void lineReadsHealthOverMax() {
        var line = (TranslatableComponent) LifeSight.line(14, 20);
        assertEquals(LifeSight.LINE_KEY, line.key());
        assertEquals("❤ %s / %s", line.fallback());
        assertEquals(
                List.of("14", "20"),
                line.arguments().stream()
                        .map(a -> PlainTextComponentSerializer.plainText().serialize(a.asComponent()))
                        .toList());
    }
}
