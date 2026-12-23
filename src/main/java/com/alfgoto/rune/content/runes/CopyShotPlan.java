package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.content.items.RareArcheryWeaponsModule;
import com.alfgoto.rune.content.items.WandsModule;
import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.weapons.AttackSpeed;
import com.alfgoto.rune.gameplay.weapons.LaserShot;
import com.alfgoto.rune.gameplay.weapons.Multishot;
import com.alfgoto.rune.gameplay.weapons.WeaponCopy;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.LivingEntity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.CrossbowMeta;
import org.bukkit.util.Vector;
import org.jspecify.annotations.Nullable;

/**
 * How a bow-like weapon copy shoots, shared by the Allay Marksman and the Turret: beams or arrows, the beam's look and
 * range, shots (reloads) per second, Multishot's extra projectiles and the bolts of one reload (Repeater, else 1).
 * {@code rocket} is the firework rocket shot in place of bolts (a crossbow Turret only, {@link #withRocket}), else null.
 */
record CopyShotPlan(
        boolean beam,
        String look,
        double range,
        double perSecond,
        int extra,
        int bolts,
        @Nullable ItemStack rocket) {

    /**
     * How {@code copy} shoots, like its weapon does in the player's hand. A wand: one beam of its own range (the Laser
     * Rune and Multishot do nothing on it). A bow or crossbow with the Laser Rune: beams of that Rank's range, ready
     * again after the laser cooldown. Else arrows, one draw per action of its Attack Speed.
     */
    static CopyShotPlan of(RuneConfig config, RuneItem item, ToolKind kind, WeaponCopy copy) {
        List<Stacking.Source> sources = copy.sources();
        if (kind == ToolKind.WAND) {
            double reach = Stacking.total(WandsModule.RANGE_EFFECT, sources);
            return new CopyShotPlan(true, WandsModule.lookId(item.rarity()), reach, copy.perSecond(), 0, 1, null);
        }
        int extra = Multishot.extra(sources);
        int rank = (int) Stacking.total(LaserRuneModule.ID, sources);
        if (rank > 0) {
            double seconds = LaserShot.cooldownSeconds(
                    config.runeNumber(LaserRuneModule.ID, "cooldown-seconds").orElse(1),
                    Stacking.total(AttackSpeed.EFFECT, sources));
            return new CopyShotPlan(
                    true, LaserRuneModule.ID, LaserRuneModule.range(config, rank), 1 / seconds, extra, 1, null);
        }
        int bolts = (int) Math.max(1, Stacking.total(RareArcheryWeaponsModule.BOLTS_EFFECT, sources));
        return new CopyShotPlan(false, "", 0, copy.perSecond(), extra, bolts, null);
    }

    /**
     * The rocket a copy of the crossbow {@code weapon} copies: the one loaded in it, else the stack in
     * {@code offHand}. A single item (a copy, nothing is used up), or null: it shoots bolts.
     */
    static @Nullable ItemStack rocketOf(ItemStack weapon, ItemStack offHand) {
        if (weapon.getType() != Material.CROSSBOW) {
            return null;
        }
        ItemStack loaded = loadedRocket(weapon);
        return loaded != null ? loaded : isRocket(offHand) ? offHand.asOne() : null;
    }

    /** The rocket loaded in the crossbow {@code weapon} (a single item, a copy), or null. */
    static @Nullable ItemStack loadedRocket(ItemStack weapon) {
        if (!(weapon.getItemMeta() instanceof CrossbowMeta crossbow)) {
            return null;
        }
        return crossbow.getChargedProjectiles().stream()
                .filter(CopyShotPlan::isRocket)
                .findFirst()
                .map(ItemStack::asOne)
                .orElse(null);
    }

    private static boolean isRocket(@Nullable ItemStack item) {
        return item != null && item.getType() == Material.FIREWORK_ROCKET;
    }

    /** This plan shooting copies of {@code rocket} (null = bolts). A beam stays a beam: the laser wins. */
    CopyShotPlan withRocket(@Nullable ItemStack rocket) {
        return beam ? this : new CopyShotPlan(false, look, range, perSecond, extra, bolts, rocket);
    }

    /** Whether a shot from {@code muzzle} can reach {@code mob}: in sight, and for a beam within its range. */
    boolean reaches(Location muzzle, LivingEntity mob) {
        return (!beam || mob.getBoundingBox().getCenter().distance(muzzle.toVector()) <= range)
                && mob.hasLineOfSight(muzzle);
    }

    /** A copy of {@code muzzle} turned to the middle of {@code mob}: where the beam at it starts. */
    static Location aimedAt(Location muzzle, LivingEntity mob) {
        Vector direction = mob.getBoundingBox().getCenter().subtract(muzzle.toVector());
        Location from = muzzle.clone();
        if (direction.lengthSquared() > 1e-6) {
            from.setDirection(direction);
        }
        return from;
    }
}
