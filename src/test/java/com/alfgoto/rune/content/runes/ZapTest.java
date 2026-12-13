package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.List;
import org.bukkit.inventory.EquipmentSlot;
import org.junit.jupiter.api.Test;

class ZapTest {

    @Test
    void piecesZapFiveTicksApart() {
        List<Integer> phases = ActiveEffects.ARMOR_SLOTS.stream().map(ZapListener::phase).toList();
        assertEquals(List.of(0, 5, 10, 15), phases);
    }

    @Test
    void handIsNotAnArmorSlot() {
        assertThrows(IllegalArgumentException.class, () -> ZapListener.phase(EquipmentSlot.HAND));
    }

    @Test
    void picksTheNearestEligibleTarget() {
        var picked = ZapTargets.nearest(List.of(
                new ZapTargets.Candidate<>("far zombie", 16, true),
                new ZapTargets.Candidate<>("near cow", 1, false),
                new ZapTargets.Candidate<>("near zombie", 4, true)));
        assertEquals("near zombie", picked.orElseThrow());
    }

    @Test
    void nothingEligibleMeansNoZap() {
        var picked = ZapTargets.nearest(List.of(new ZapTargets.Candidate<>("cow", 1, false)));
        assertTrue(picked.isEmpty());
    }

    @Test
    void hostileOrAttackingMobsAreEligible() {
        assertTrue(ZapTargets.isTargetEligible(true, false));
        assertTrue(ZapTargets.isTargetEligible(false, true));
        assertFalse(ZapTargets.isTargetEligible(false, false));
    }
}
