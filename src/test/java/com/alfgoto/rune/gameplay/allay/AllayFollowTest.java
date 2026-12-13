package com.alfgoto.rune.gameplay.allay;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.gameplay.allay.AllayFollow.Move;
import com.alfgoto.rune.gameplay.effects.Stacking;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class AllayFollowTest {

    @Test
    void otherDimensionTeleports() {
        assertEquals(Move.TELEPORT, AllayFollow.decide(false, 0, 3, 10));
    }

    @Test
    void beyondMaxDistanceTeleports() {
        assertEquals(Move.TELEPORT, AllayFollow.decide(true, 10.5, 3, 10));
    }

    @Test
    void midDistanceFlies() {
        assertEquals(Move.FLY, AllayFollow.decide(true, 6, 3, 10));
    }

    @Test
    void closeHovers() {
        assertEquals(Move.HOVER, AllayFollow.decide(true, 2, 3, 10));
    }

    @Test
    void onlyAllayEffectsWithAValueCount() {
        Set<String> ids = Set.of("test_allay");
        assertEquals(true, AllayService.anyAllay(List.of(new Stacking.Source("test_allay", 1)), ids));
        assertEquals(false, AllayService.anyAllay(List.of(new Stacking.Source("fortune", 1)), ids));
        assertEquals(false, AllayService.anyAllay(List.of(new Stacking.Source("test_allay", 0)), ids));
    }
}
