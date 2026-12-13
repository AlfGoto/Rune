package com.alfgoto.rune.gameplay.danger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MobStatsTest {

    private static final MobStats.Settings S = new MobStats.Settings(0.06, 0.04, 0.01, 0.345);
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
}
