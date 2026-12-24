package com.alfgoto.rune.content.bearers;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Mob;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Zap on a Rune Bearer: players only, the nearest one in range. */
class ZapBearerTest {

    private ServerMock server;
    private WorldMock world;
    private final List<String> hits = new ArrayList<>();

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("far");
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private PlayerMock player(String name, double x, GameMode mode) {
        PlayerMock player = server.addPlayer(name);
        player.setLocation(new Location(world, x, 64, 0));
        player.setGameMode(mode);
        return player;
    }

    private void zap(EntityType type, int rank) {
        Mob mob = (Mob) world.spawnEntity(new Location(world, 0, 64, 0), type);
        new ZapBearer(
                        ZapBearerModule.settings(YamlConfiguration.loadConfiguration(new InputStreamReader(
                                getClass().getResourceAsStream("/config.yml"), StandardCharsets.UTF_8))),
                        (bearer, target) -> true,
                        (bearer, target, damage) -> hits.add(target.getName() + " " + damage))
                .act(mob, rank);
    }

    @Test
    void zapsOnlyTheNearestPlayerInRangeNeverAMob() {
        world.spawnEntity(new Location(world, 1, 64, 0), EntityType.ZOMBIE);
        world.spawnEntity(new Location(world, 1, 64, 0), EntityType.COW);
        player("Creative", 1, GameMode.CREATIVE);
        player("Near", 2, GameMode.SURVIVAL);
        player("Farther", 4, GameMode.SURVIVAL);

        zap(EntityType.HUSK, 2);

        assertEquals(List.of("Near 4.0"), hits);
    }

    @Test
    void nothingBeyond5Blocks() {
        player("Away", 6, GameMode.SURVIVAL);

        zap(EntityType.HUSK, 1);

        assertEquals(List.of(), hits);
    }

    @Test
    void aCalmNeutralMobDoesNotZap() {
        player("Near", 2, GameMode.SURVIVAL);

        zap(EntityType.ENDERMAN, 1);

        assertEquals(List.of(), hits);
    }
}
