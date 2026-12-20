package com.alfgoto.rune.gameplay.weapons;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.gameplay.effects.Stacking;
import java.util.List;
import org.junit.jupiter.api.Test;

class WeaponDamageTest {

    @Test
    void twoDamageSourcesMultiply() {
        var sources = List.of(new Stacking.Source("damage", 100), new Stacking.Source("damage", 100));
        assertEquals(40, WeaponDamage.apply(10, sources), 1e-9);
    }

    @Test
    void otherEffectsDoNotChangeDamage() {
        var sources = List.of(new Stacking.Source("fortune", 100), new Stacking.Source("damage", 60));
        assertEquals(16, WeaponDamage.apply(10, sources), 1e-9);
    }

    @Test
    void noSourceKeepsTheBaseDamage() {
        assertEquals(7, WeaponDamage.apply(7, List.of()), 1e-9);
    }
}
