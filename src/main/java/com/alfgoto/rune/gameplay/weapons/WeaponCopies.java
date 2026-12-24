package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolStats;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Firework;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.util.Vector;

/**
 * The shared weapon copy service (docs/architecture.md, "weapon copy"). It takes a {@link WeaponCopy} of the weapon a
 * player holds and makes a copy hit a mob "as the player", with the weapon's damage and every effect.
 *
 * <p>A copy hit is a normal damage by the player, so every effect that listens to hits (Wither, Smite, Bane of
 * Arthropods, kill XP) works on it. Its damage % is already in {@link WeaponCopy#hitDamage()}: {@link #isCopyHit()}
 * tells {@link WeaponDamageListener} not to multiply it a second time with the damage % of the weapon in the hand.
 */
public final class WeaponCopies {

    private final ItemRegistry items;
    private final ActiveEffects effects;
    private final FlatArrows flat;
    private final RocketVolley volley;
    private WeaponCopy hitting;
    /** Arrows and rockets a copy shot, by id: the copy they carry (its effects), forgotten when they are gone. */
    private final Map<UUID, WeaponCopy> shotArrows = new HashMap<>();

    public WeaponCopies(ItemRegistry items, ActiveEffects effects, FlatArrows flat, RocketVolley volley) {
        this.items = items;
        this.effects = effects;
        this.flat = flat;
        this.volley = volley;
    }

    /** A copy of {@code tool} (the weapon in the main hand of {@code player}), or empty when it is not a Rune weapon. */
    public Optional<WeaponCopy> copyOf(Player player, ItemStack tool) {
        return copyOf(tool, effects.tool(player));
    }

    /** A copy of {@code tool} with the given effect sources (a weapon elsewhere in the hotbar, not in the hand). */
    public Optional<WeaponCopy> copyOf(ItemStack tool, List<Stacking.Source> sources) {
        return items.of(tool).flatMap(items::toolStats).filter(stats -> stats.damage() > 0).map(stats -> {
            ItemStack single = tool.clone();
            single.setAmount(1);
            return new WeaponCopy(single, isSwordLike(stats), stats.damage(), stats.attackSpeed(), sources);
        });
    }

    /** Makes the copy hit {@code target} as {@code owner}, with the damage of the weapon and its effects (normal knockback). */
    public void hit(WeaponCopy copy, Player owner, LivingEntity target) {
        hit(copy, owner, target, false);
    }

    /** Same as {@link #hit}, but the target's velocity is put back after the damage: no knockback (the Turret). */
    public void hitNoKnockback(WeaponCopy copy, Player owner, LivingEntity target) {
        hit(copy, owner, target, true);
    }

    private void hit(WeaponCopy copy, Player owner, LivingEntity target, boolean noKnockback) {
        WeaponCopy before = hitting;
        hitting = copy;
        Vector velocity = target.getVelocity();
        try {
            target.damage(copy.hitDamage(), owner);
            if (noKnockback) {
                target.setVelocity(velocity);
            }
        } finally {
            hitting = before;
        }
    }

    /**
     * One hit of the copy with no arrow or beam to carry it (Arrow Rain: a mob every arrow missed): an arrow-type
     * damage by {@code owner}, so Wither and Archery XP see it like a beam. It always lands (hit delay reset), never
     * pushes, and only hurts what {@link WeaponCopy#mayHurt} allows. No {@link CopyShotEvent}: nothing was shot.
     */
    public void strike(WeaponCopy copy, Player owner, LivingEntity target) {
        if (!copy.mayHurt(target)) {
            return;
        }
        DamageSource source = DamageSource.builder(DamageType.ARROW)
                .withCausingEntity(owner)
                .withDirectEntity(owner)
                .build();
        Vector velocity = target.getVelocity();
        during(copy, () -> {
            target.setNoDamageTicks(0);
            target.damage(copy.hitDamage(), source);
            target.setVelocity(velocity);
        });
    }

    /**
     * Runs extra damage that belongs to {@code copy} (the lightning of its arrow): listeners read the copy's effects
     * ({@link #hittingCopy}), not the owner's held item. The damage itself is up to the caller.
     */
    public void during(WeaponCopy copy, Runnable damage) {
        WeaponCopy before = hitting;
        hitting = copy;
        try {
            damage.run();
        } finally {
            hitting = before;
        }
    }

    /**
     * Makes a bow-like copy shoot one arrow from {@code muzzle} at {@code target}, as {@code owner}: the arrow
     * remembers the copy's damage (damage % included, so nothing is multiplied twice), cannot be picked up and never
     * pushes the mob. It carries the copy for later effects ({@link #copyOfArrow}) and fires a {@link CopyShotEvent}
     * (weapon Traits). Returns the arrow.
     */
    public Arrow shoot(WeaponCopy copy, Player owner, Location muzzle, LivingEntity target, ShotWeapon shots, double speed) {
        Vector direction = target.getEyeLocation().toVector().subtract(muzzle.toVector());
        return shoot(copy, owner, muzzle, direction, shots, speed);
    }

    /** Same, along {@code aim} (any length): the caller picks the angle (gravity, Multishot's fan). */
    public Arrow shoot(WeaponCopy copy, Player owner, Location muzzle, Vector aim, ShotWeapon shots, double speed) {
        forgetGoneShots();
        Vector direction = aim.lengthSquared() < 1e-6 ? new Vector(0, 0, 1) : aim.clone().normalize();
        Arrow arrow = muzzle.getWorld().spawnArrow(muzzle, direction, (float) speed, 0f);
        arrow.setShooter(owner);
        arrow.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);
        shots.remember(arrow, copy.hitDamage());
        Piercing.apply(arrow, copy.sources());
        if (flat.apply(arrow, copy.sources())) {
            flat.watch(List.of(arrow));
        }
        shotArrows.put(arrow.getUniqueId(), copy);
        Bukkit.getPluginManager().callEvent(new CopyShotEvent(owner, copy, muzzle, arrow, null, List.of()));
        return arrow;
    }

    /**
     * Makes a crossbow copy shoot one firework rocket per mob of {@code targets} from {@code muzzle}, straight at it, as
     * {@code owner}: each is a copy of {@code rocket} (stars, flight duration), flying like a crossbow shot. No item is
     * used. Like a player's crossbow rocket it remembers the copy's damage and weapon, and like every copy shot it
     * carries the copy ({@link #copyOfArrow}) and only hurts what {@link WeaponCopy#mayHurt} allows, so never the
     * owner. Every rocket of the call counts on a mob several of them reach ({@link RocketVolley}). No
     * {@link CopyShotEvent}: weapon Traits act on arrows and beams only. Returns the rockets.
     */
    public List<Firework> shootRockets(
            WeaponCopy copy,
            Player owner,
            Location muzzle,
            List<? extends LivingEntity> targets,
            ItemStack rocket,
            ShotWeapon shots,
            double speed) {
        forgetGoneShots();
        FireworkMeta meta = (FireworkMeta) rocket.getItemMeta();
        List<Firework> rockets = new ArrayList<>();
        for (LivingEntity target : targets) {
            Vector aim = target.getBoundingBox().getCenter().subtract(muzzle.toVector());
            Vector direction = aim.lengthSquared() < 1e-6 ? new Vector(0, 0, 1) : aim.normalize();
            Firework firework = muzzle.getWorld().spawn(muzzle, Firework.class, spawned -> {
                spawned.setFireworkMeta(meta);
                spawned.setShotAtAngle(true); // flies straight, not up
                spawned.setShooter(owner);
                spawned.setVelocity(direction.clone().multiply(speed));
            });
            shots.remember(firework, copy.hitDamage());
            shots.rememberWeapon(firework, copy.weapon());
            shotArrows.put(firework.getUniqueId(), copy);
            if (rockets.isEmpty()) {
                volley.start(firework);
            } else {
                volley.join(firework, rockets.getFirst());
            }
            rockets.add(firework);
        }
        return rockets;
    }

    private void forgetGoneShots() {
        shotArrows.keySet().removeIf(id -> Bukkit.getEntity(id) == null);
    }

    /**
     * Makes a bow-like copy fire a {@link LaserShot} from {@code muzzle} (its direction is the aim) as
     * {@code owner}. {@code turned}: an extra beam of Multishot (it also hurts a mob just hit). Only the mobs of
     * {@link WeaponCopy#mayHurt} are hurt. It is a copy hit: Wither and kill XP read the copy, never the held item.
     * Fires a {@link CopyShotEvent}. Returns the mobs hit.
     */
    public List<Mob> beam(
            WeaponCopy copy,
            Player owner,
            Location muzzle,
            LaserShot laser,
            String effectId,
            double range,
            boolean turned) {
        return beam(copy, owner, muzzle, laser, effectId, range, turned, copy::mayHurt);
    }

    private List<Mob> beam(
            WeaponCopy copy,
            Player owner,
            Location muzzle,
            LaserShot laser,
            String effectId,
            double range,
            boolean turned,
            Predicate<? super Mob> canHit) {
        WeaponCopy before = hitting;
        hitting = copy;
        LaserShot.Beam beam;
        try {
            beam = laser.fire(
                    owner,
                    muzzle,
                    effectId,
                    range,
                    copy.hitDamage(),
                    turned,
                    new ArrayList<>(),
                    canHit);
        } finally {
            hitting = before;
        }
        Bukkit.getPluginManager().callEvent(new CopyShotEvent(owner, copy, muzzle, null, beam.end(), beam.hits()));
        return beam.hits();
    }

    /** A straight {@link #beam} that never pushes: every mob it hurts keeps its velocity (the Turret). */
    public List<Mob> beamNoKnockback(
            WeaponCopy copy, Player owner, Location muzzle, LaserShot laser, String effectId, double range) {
        Map<Mob, Vector> velocities = new HashMap<>();
        // The beam asks about each mob before it hurts it: the moment to remember its velocity.
        List<Mob> hits = beam(copy, owner, muzzle, laser, effectId, range, false, mob -> {
            if (!copy.mayHurt(mob)) {
                return false;
            }
            velocities.put(mob, mob.getVelocity());
            return true;
        });
        hits.forEach(mob -> mob.setVelocity(velocities.get(mob)));
        return hits;
    }

    /** The copy that shot {@code projectile} (its effect sources, not the owner's held item), or null. */
    public WeaponCopy copyOfArrow(Entity projectile) {
        return shotArrows.get(projectile.getUniqueId());
    }

    /** True while {@link #hit} runs: that damage already has its damage %. */
    public boolean isCopyHit() {
        return hitting != null;
    }

    /** The copy hitting right now (its effect sources, not the player's held item), or null. */
    public WeaponCopy hittingCopy() {
        return hitting;
    }

    /** The weapon of the copy hitting right now (a kill inside {@link #hit} is a kill by this weapon), or null. */
    public ItemStack hittingWeapon() {
        return hitting == null ? null : hitting.weapon();
    }

    private static boolean isSwordLike(ToolStats stats) {
        ToolKind kind = stats.kind();
        return kind == ToolKind.SWORD
                || kind == ToolKind.DAGGER
                || kind == ToolKind.AXE
                || kind == ToolKind.TRIDENT;
    }
}
