package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.effects.Stacking;
import java.util.List;
import java.util.Set;
import org.bukkit.util.Vector;

/**
 * The weapon damage pipeline (docs/jobs/combat-archery.md, Q2): every damage % source <b>multiplies</b>
 * (+100% and +100% on 10 damage = 40). Every other effect still adds up (Stacking). Pure maths; the hits and shots
 * that use it are in {@link WeaponDamageListener} and {@link BowShotListener}.
 *
 * <p>A new damage % Rune adds its effect id to {@link #EFFECT_IDS}. Smite and Bane of Arthropods are in
 * {@link #AGAINST}: they multiply only against their mob type. Backstab is there too, but only when the attacker
 * and target face the same way (picked in {@link WeaponDamageListener}).
 */
public final class WeaponDamage {

    /** Effect id of the Damage Rune. */
    public static final String DAMAGE = "damage";

    /** The effects that are a damage % and so multiply. */
    public static final Set<String> EFFECT_IDS = Set.of(DAMAGE);

    /** Effect id of the Smite Rune (damage % against undead). */
    public static final String SMITE = "smite";

    /** Effect id of the Bane of Arthropods Rune (damage % against arthropods). */
    public static final String BANE_OF_ARTHROPODS = "bane_of_arthropods";

    /** Effect id of the Shadow Dagger's damage % (only when the attacker and mob face the same way). */
    public static final String BACKSTAB = "backstab";

    /** The damage % effects that only count against their mob type or hit direction (they multiply too). */
    public static final Set<String> AGAINST = Set.of(SMITE, BANE_OF_ARTHROPODS, BACKSTAB);

    private WeaponDamage() {}

    /** True when both horizontal directions point the same way, within {@code angleDegrees}. */
    public static boolean isBehind(Vector attackerLook, Vector mobFacing, double angleDegrees) {
        Vector attacker = new Vector(attackerLook.getX(), 0, attackerLook.getZ());
        Vector mob = new Vector(mobFacing.getX(), 0, mobFacing.getZ());
        if (attacker.lengthSquared() < 1e-6 || mob.lengthSquared() < 1e-6) {
            return false;
        }
        return attacker.normalize().dot(mob.normalize()) >= Math.cos(Math.toRadians(angleDegrees));
    }

    /** The factor of the damage % sources among {@code sources} (no mob type): each one is {@code 1 + value / 100}. */
    public static double multiplier(List<Stacking.Source> sources) {
        return multiplier(sources, Set.of());
    }

    /** Same, and the {@link #AGAINST} effects in {@code typed} (the ones the target is weak to) count too. */
    public static double multiplier(List<Stacking.Source> sources, Set<String> typed) {
        double factor = 1;
        for (Stacking.Source source : sources) {
            if (EFFECT_IDS.contains(source.effectId()) || typed.contains(source.effectId())) {
                factor *= 1 + source.value() / 100.0;
            }
        }
        return factor;
    }

    /** {@code base} damage after every damage % source of {@code sources}. */
    public static double apply(double base, List<Stacking.Source> sources) {
        return base * multiplier(sources);
    }

    /** {@code base} damage after the damage % sources, plus the {@code typed} ones the target is weak to. */
    public static double apply(double base, List<Stacking.Source> sources, Set<String> typed) {
        return base * multiplier(sources, typed);
    }
}
