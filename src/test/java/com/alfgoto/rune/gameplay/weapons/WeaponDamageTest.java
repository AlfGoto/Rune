package com.alfgoto.rune.gameplay.weapons;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.gameplay.effects.Stacking;
import java.util.List;
import java.util.Set;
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
    void smiteOnlyCountsAgainstItsMobType() {
        var sources = List.of(new Stacking.Source("smite", 40));
        assertEquals(14, WeaponDamage.applyAgainst(10, sources, Set.of("smite")), 1e-9);
        assertEquals(10, WeaponDamage.applyAgainst(10, sources, Set.of("bane_of_arthropods")), 1e-9);
        assertEquals(10, WeaponDamage.apply(10, sources), 1e-9);
    }

    @Test
    void smiteMultipliesWithDamage() {
        var sources = List.of(new Stacking.Source("damage", 100), new Stacking.Source("smite", 100));
        double damage = WeaponDamage.apply(10, sources);
        assertEquals(20, damage, 1e-9);
        assertEquals(40, WeaponDamage.applyAgainst(damage, sources, Set.of("smite")), 1e-9);
        assertEquals(20, WeaponDamage.applyAgainst(damage, sources, Set.of()), 1e-9);
    }

    @Test
    void backstabIsATypeSpecificDamageSource() {
        var sources = List.of(new Stacking.Source(WeaponDamage.BACKSTAB, 100));
        assertEquals(20, WeaponDamage.applyAgainst(10, sources, Set.of(WeaponDamage.BACKSTAB)), 1e-9);
        assertEquals(10, WeaponDamage.applyAgainst(10, sources, Set.of()), 1e-9);
    }

    @Test
    void noSourceKeepsTheBaseDamage() {
        assertEquals(7, WeaponDamage.apply(7, List.of()), 1e-9);
    }
}
