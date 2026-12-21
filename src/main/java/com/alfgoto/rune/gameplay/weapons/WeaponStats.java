package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ToolStats;
import java.util.List;

/**
 * The <b>total</b> attack stats of one weapon: its base ({@link ToolStats}) after its own Trait and installed Runes.
 * The only place that puts the two together, so the tooltip, the melee hits, the shots and the weapon copies always
 * agree.
 *
 * <p>Effects that depend on the target (Smite, Bane of Arthropods) are not in it: see
 * {@link WeaponDamage#applyAgainst}.
 *
 * @param damage the damage of one full-power action, after every damage % (they multiply, Q2)
 * @param attackSpeed full-power actions per second, after the Attack Speed % (Q27)
 */
public record WeaponStats(double damage, double attackSpeed) {

    /** The total stats of a weapon with the base {@code base} and the effect sources {@code sources}. */
    public static WeaponStats of(ToolStats base, List<Stacking.Source> sources) {
        return of(base.damage(), base.attackSpeed(), sources);
    }

    /** Same, from the two base numbers. */
    static WeaponStats of(double damage, double attackSpeed, List<Stacking.Source> sources) {
        return new WeaponStats(
                WeaponDamage.apply(damage, sources),
                AttackSpeed.perSecond(attackSpeed, Stacking.total(AttackSpeed.EFFECT, sources)));
    }
}
