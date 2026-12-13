package com.alfgoto.rune.gameplay.danger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStreamReader;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class MobStatsTest {

    private static final MobStats.Settings S = new MobStats.Settings(0.05, 0.05, 0.01, 0.345);
    private static final double ZOMBIE = 0.23;
    private static final double BABY_ZOMBIE = 0.23 * 1.5;

    @Test
    void farMobIsStrongerThanNearMob() {
        MobStats.Boost near = MobStats.boost(S, 5, ZOMBIE);
        MobStats.Boost far = MobStats.boost(S, 30, ZOMBIE);
        assertTrue(far.health() > near.health());
        assertTrue(far.damage() > near.damage());
        assertTrue(far.speed() > near.speed());
    }

    @Test
    void spawnByDayDoublesHealthAndDamage() {
        MobStats.Boost spawn = MobStats.boost(S, 20, ZOMBIE);
        assertEquals(1.0, spawn.health(), 1e-9);
        assertEquals(1.0, spawn.damage(), 1e-9);
    }

    @Test
    void speedNeverAboveBabyZombie() {
        for (double level : new double[] {0, 5, 30, 100, 10_000}) {
            MobStats.Boost boost = MobStats.boost(S, level, ZOMBIE);
            assertTrue(ZOMBIE * (1 + boost.speed()) <= BABY_ZOMBIE + 1e-9);
        }
    }

    @Test
    void fasterMobIsNotBoostedNorSlowed() {
        assertEquals(0, MobStats.boost(S, 1000, 0.5).speed());
    }

    @Test
    void bundledConfigHasMobStats() throws Exception {
        try (var in = getClass().getResourceAsStream("/config.yml")) {
            var config = YamlConfiguration.loadConfiguration(new InputStreamReader(in));
            assertEquals(0.05, config.getDouble("danger.mob-stats.health-per-level"), 1e-9);
            assertEquals(0.05, config.getDouble("danger.mob-stats.damage-per-level"), 1e-9);
            assertEquals(20, config.getDouble("danger.base.overworld"));
            assertEquals(50, config.getDouble("danger.base.nether"));
            assertEquals(20, config.getDouble("danger.base.end"));
            assertTrue(config.getDouble("danger.mob-stats.speed-per-level") > 0);
            assertTrue(config.getDouble("danger.mob-stats.max-speed") > 0);
        }
    }
}
