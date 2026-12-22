package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.zap.ZapTargets;
import java.util.List;
import org.bukkit.entity.Entity;
import org.bukkit.inventory.ItemStack;

/**
 * A weapon copy (docs/jobs/combat-archery.md, Q45): a snapshot of a weapon and <b>every</b> effect it carries, taken
 * when something starts acting with the weapon in place of the player (Turret, Arrow Rain, Blade Orbit, the Allay;
 * Boomerang later). The copy does not change if the player swaps the weapon or its Runes afterwards.
 *
 * <p>Pure data and maths: how hard it hits ({@link #hitDamage()}) and how often ({@link #perSecond()}). The hit itself
 * is {@link WeaponCopies#hit}.
 *
 * @param weapon the weapon (a one-item clone: what a display shows)
 * @param swordLike true for a sword, dagger or axe (it hits); false for a bow-like weapon (it will shoot)
 * @param damage the base damage of one full-power action, before any damage %
 * @param baseAttackSpeed the base full-power actions per second, before the Attack Speed Rune
 * @param sources every effect source of the weapon (Runes and Trait)
 * @param hitsAllMobs what its shots may hurt ({@link #mayHurt}): false = hostile mobs only (Turret, Allay Marksman),
 *     true = every mob, like a laser (Arrow Rain)
 */
public record WeaponCopy(
        ItemStack weapon,
        boolean swordLike,
        double damage,
        double baseAttackSpeed,
        List<Stacking.Source> sources,
        boolean hitsAllMobs) {

    /** A copy whose shots only hurt hostile mobs. */
    public WeaponCopy(
            ItemStack weapon, boolean swordLike, double damage, double baseAttackSpeed, List<Stacking.Source> sources) {
        this(weapon, swordLike, damage, baseAttackSpeed, sources, false);
    }

    /** The same copy, but its shots (arrows, beams and their Trait effects) hurt every mob. */
    public WeaponCopy againstAllMobs() {
        return new WeaponCopy(weapon, swordLike, damage, baseAttackSpeed, sources, true);
    }

    /** Whether a shot of this copy (arrow or beam) may hurt {@code target}. Never a player or an ignored mob. */
    public boolean mayHurt(Entity target) {
        return hitsAllMobs ? LaserShot.isTarget(target) : ZapTargets.isTarget(target);
    }

    /** The total stats of the copied weapon. */
    public WeaponStats stats() {
        return WeaponStats.of(damage, baseAttackSpeed, sources);
    }

    /** The damage of one action: the base damage after every damage % source (they multiply, Q2). */
    public double hitDamage() {
        return stats().damage();
    }

    /** Full-power actions per second, with the Attack Speed % of the weapon. */
    public double perSecond() {
        return stats().attackSpeed();
    }

    /** {@link #perSecond()} times a multiplier (the Turret's slower clock); never below 0. */
    public double perSecond(double multiplier) {
        return perSecond() * Math.max(0, multiplier);
    }

    /** The result of one tick of a copy's own attack clock: whole actions to do now, and the charge left. */
    public record Step(int actions, double charge) {}

    /**
     * One tick of the attack clock. {@code charge} is the part of an action already filled (1 = ready). It fills by
     * {@code perSecond / 20} each tick; every whole unit is one action (so 1.6 per second hits 8 times in 5 s).
     */
    public static Step advance(double charge, double perSecond) {
        double total = charge + Math.max(0, perSecond) / 20.0;
        int actions = (int) Math.floor(total + 1e-9);
        return new Step(actions, Math.max(0, total - actions));
    }
}
