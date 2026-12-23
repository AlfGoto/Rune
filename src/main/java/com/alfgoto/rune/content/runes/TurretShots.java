package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.weapons.HomingListener;
import com.alfgoto.rune.gameplay.weapons.LaserShot;
import com.alfgoto.rune.gameplay.weapons.ShotWeapon;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponCopy;
import com.alfgoto.rune.gameplay.zap.ZapTargets;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

/**
 * One action of a bow-like turret (bow, crossbow, wand): it picks random hostile mobs in reach that it can shoot, one
 * per projectile (1 + Multishot's extra), never the same mob twice, and shoots each with an arrow, a firework rocket or
 * a beam ({@link CopyShotPlan}). Arrows bend with Homing, rockets fly straight. Beams never push. It never plays the
 * sword turret's slash: arrows and rockets have their own look ({@link #ARROW_LOOK}, {@link #ROCKET_LOOK}, at the
 * muzzle) and a beam only has the beam's look.
 */
final class TurretShots {

    /** The effect id of one volley of turret arrows. */
    static final String ARROW_LOOK = "turret_shot";

    /** The effect id of one volley of turret rockets. */
    static final String ROCKET_LOOK = "turret_rocket";

    /** How high above its spot the turret shoots from. */
    private static final double MUZZLE_HEIGHT = 1.2;

    private final WeaponCopies copies;
    private final ShotWeapon shots;
    private final LaserShot laser;
    private final HomingListener homing;
    private final double radius;
    private final double arrowSpeed;
    private final double rocketSpeed;

    TurretShots(
            WeaponCopies copies,
            ShotWeapon shots,
            LaserShot laser,
            HomingListener homing,
            double radius,
            double arrowSpeed,
            double rocketSpeed) {
        this.copies = copies;
        this.shots = shots;
        this.laser = laser;
        this.homing = homing;
        this.radius = radius;
        this.arrowSpeed = arrowSpeed;
        this.rocketSpeed = rocketSpeed;
    }

    /** Shoots once from the turret at {@code spot}. False when no mob can be shot: nothing happens. */
    boolean fire(Player owner, Location spot, WeaponCopy copy, CopyShotPlan plan) {
        Location muzzle = spot.clone().add(0, MUZZLE_HEIGHT, 0);
        List<LivingEntity> candidates = new ArrayList<>(ZapTargets.hostilesNear(spot, radius, Integer.MAX_VALUE));
        candidates.removeIf(mob -> !plan.reaches(muzzle, mob));
        if (candidates.isEmpty()) {
            return false;
        }
        List<LivingEntity> chosen = TurretModule.pickDifferent(candidates, 1 + plan.extra());
        if (plan.beam()) {
            chosen.forEach(target -> beam(owner, muzzle, target, copy, plan));
        } else if (plan.rocket() != null) {
            EffectUsedEvent.fire(owner, ROCKET_LOOK, muzzle, List.of(), 0);
            copies.shootRockets(copy, owner, muzzle, chosen, plan.rocket(), shots, rocketSpeed);
        } else {
            EffectUsedEvent.fire(owner, ARROW_LOOK, muzzle, List.of(), 0);
            List<AbstractArrow> arrows = new ArrayList<>();
            chosen.forEach(target -> arrows.add(copies.shoot(copy, owner, muzzle, target, shots, arrowSpeed)));
            homing.track(owner, arrows, copy.sources());
        }
        return true;
    }

    private void beam(Player owner, Location muzzle, LivingEntity target, WeaponCopy copy, CopyShotPlan plan) {
        Location from = CopyShotPlan.aimedAt(muzzle, target);
        copies.beamNoKnockback(copy, owner, from, laser, plan.look(), plan.range());
    }
}
