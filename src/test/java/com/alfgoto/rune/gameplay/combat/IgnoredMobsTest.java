package com.alfgoto.rune.gameplay.combat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.gameplay.zap.ZapTargets;
import org.bukkit.entity.Zombie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** The shared check that keeps prop mobs (the parked Flying Sword's Shulkers) out of every mob picker. */
class IgnoredMobsTest {

    private ServerMock server;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        player = server.addPlayer();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void aTaggedMobIsIgnoredAndANormalOneIsNot() {
        Zombie prop = player.getWorld().spawn(player.getLocation(), Zombie.class);
        Zombie normal = player.getWorld().spawn(player.getLocation(), Zombie.class);
        IgnoredMobs.mark(prop);
        assertTrue(IgnoredMobs.isIgnored(prop));
        assertFalse(IgnoredMobs.isIgnored(normal));
    }

    @Test
    void theZapPickerSkipsATaggedMobButKeepsANormalOne() {
        Zombie prop = player.getWorld().spawn(player.getLocation(), Zombie.class);
        Zombie normal = player.getWorld().spawn(player.getLocation(), Zombie.class);
        IgnoredMobs.mark(prop);
        assertFalse(ZapTargets.isTarget(prop));
        assertTrue(ZapTargets.isTarget(normal));
    }
}
