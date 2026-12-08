package com.alfgoto.rune.gameplay.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class RepairKitListenerTest {

    @Test
    void aKitRestoresAQuarterOfMaxDurability() {
        assertEquals(125, RepairKitListener.perKit(500, 0.25));
        assertEquals(1, RepairKitListener.perKit(1, 0.01));
    }

    @Test
    void onlyTheKitsNeededAreUsed() {
        assertEquals(1, RepairKitListener.kitsUsed(10, 125, 5));
        assertEquals(4, RepairKitListener.kitsUsed(500, 125, 64));
        assertEquals(3, RepairKitListener.kitsUsed(500, 125, 3));
        assertEquals(2, RepairKitListener.kitsUsed(126, 125, 64));
    }

    @Test
    void badConfigIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new RepairKitListener(null, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new RepairKitListener(null, 1.5, 1));
        assertThrows(IllegalArgumentException.class, () -> new RepairKitListener(null, 0.25, -1));
    }
}
