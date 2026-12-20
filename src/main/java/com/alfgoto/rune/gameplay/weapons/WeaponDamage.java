package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.effects.Stacking;
import java.util.List;
import java.util.Set;

/**
 * The weapon damage pipeline (docs/jobs/combat-archery.md, Q2): every damage % source <b>multiplies</b>
 * (+100% and +100% on 10 damage = 40). Every other effect still adds up (Stacking). Pure maths; the hits and shots
 * that use it are in {@link WeaponDamageListener} and {@link BowShotListener}.
 *
 * <p>A new damage % Rune adds its effect id to {@link #EFFECT_IDS}. Smite and Bane of Arthropods are not here:
 * they only count against their mob type.
 */
public final class WeaponDamage {

    /** Effect id of the Damage Rune. */
    public static final String DAMAGE = "damage";

    /** The effects that are a damage % and so multiply. */
    public static final Set<String> EFFECT_IDS = Set.of(DAMAGE);

    private WeaponDamage() {}

    /** The factor of the damage % sources among {@code sources}: each one is {@code 1 + value / 100}. */
    public static double multiplier(List<Stacking.Source> sources) {
        double factor = 1;
        for (Stacking.Source source : sources) {
            if (EFFECT_IDS.contains(source.effectId())) {
                factor *= 1 + source.value() / 100.0;
            }
        }
        return factor;
    }

    /** {@code base} damage after every damage % source of {@code sources}. */
    public static double apply(double base, List<Stacking.Source> sources) {
        return base * multiplier(sources);
    }
}
