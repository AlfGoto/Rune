package com.alfgoto.rune.gameplay.combat;

import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Firework;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Trident;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Which weapon made a kill (docs/services/kill-weapon.md): the weapon of the last hit, never just the item in hand.
 * Ask it while the mob dies ({@code EntityDeathEvent}).
 */
public final class KillWeapon {

    /** The weapon of a kill (a snapshot for a shot, a wound or a weapon copy) and whether it is an Archery kill. */
    public record Kill(ItemStack weapon, boolean ranged) {}

    /** The damage types of Runes that hurt by themselves, never of a weapon: Zap and Allay Guardian, crashes, Thorns. */
    private static final Set<DamageType> RUNE_HITS =
            Set.of(DamageType.LIGHTNING_BOLT, DamageType.EXPLOSION, DamageType.THORNS);

    private final Predicate<ItemStack> swordLike;
    private final Predicate<ItemStack> bowLike;
    private final Supplier<ItemStack> copyWeapon;
    private final Supplier<ItemStack> woundWeapon;
    private final Function<Entity, ItemStack> shotWeapon;
    private final Function<LivingEntity, ItemStack> fireWeapon;

    /** The four sources may give null: see {@link KillXpListener}'s constructors. */
    KillWeapon(
            Predicate<ItemStack> swordLike,
            Predicate<ItemStack> bowLike,
            Supplier<ItemStack> copyWeapon,
            Supplier<ItemStack> woundWeapon,
            Function<Entity, ItemStack> shotWeapon,
            Function<LivingEntity, ItemStack> fireWeapon) {
        this.swordLike = swordLike;
        this.bowLike = bowLike;
        this.copyWeapon = copyWeapon;
        this.woundWeapon = woundWeapon;
        this.shotWeapon = shotWeapon;
        this.fireWeapon = fireWeapon;
    }

    /** The weapon {@code killer} killed {@code mob} with; empty when it is no weapon kill (fists, a vanilla trident). */
    public Optional<Kill> of(LivingEntity mob, Player killer) {
        // A fire or a Wither wound counts for the weapon that made it, not the item in hand.
        ItemStack lingering = fireWeapon.apply(mob);
        EntityDamageByEntityEvent hit =
                mob.getLastDamageCause() instanceof EntityDamageByEntityEvent byEntity ? byEntity : null;
        ItemStack wound = woundWeapon.get();
        if (lingering == null && wound != null && hit != null && hit.getDamager().equals(killer)) {
            lingering = wound;
        }
        if (lingering != null && !lingering.getType().isAir()) {
            return Optional.of(new Kill(lingering, !swordLike.test(lingering)));
        }
        if (hit == null) {
            return Optional.empty();
        }
        ItemStack held = killer.getInventory().getItemInMainHand();
        Optional<ItemStack> weapon = weaponOf(hit, killer, held);
        if (weapon.isEmpty()) {
            // Zap, Allay Guardian, Ground Slam, Dive Bomb, Thorns: the held weapon decides the Job, else Combat.
            return isRuneHit(hit, killer) ? Optional.of(new Kill(held, bowLike.test(held))) : Optional.empty();
        }
        // A laser shot (wand or Laser Rune) is an arrow-type hit caused by the player: it counts for Archery.
        // A thrown trident is an arrow to the server, but a Combat weapon.
        boolean ranged = (hit.getDamager() instanceof AbstractArrow && !(hit.getDamager() instanceof Trident))
                || hit.getDamager() instanceof Firework
                || isLaser(hit, killer);
        return weapon.map(stack -> new Kill(stack, ranged));
    }

    /** A laser shot hits with the arrow damage type, caused and delivered by the player (`LaserShot`). */
    private static boolean isLaser(EntityDamageByEntityEvent hit, Player killer) {
        return hit.getDamager().equals(killer) && hit.getDamageSource().getDamageType() == DamageType.ARROW;
    }

    /** A hit of a Rune that hurts by itself, delivered by the player. */
    private static boolean isRuneHit(EntityDamageByEntityEvent hit, Player killer) {
        return hit.getDamager().equals(killer) && RUNE_HITS.contains(hit.getDamageSource().getDamageType());
    }

    /** The weapon of a kill, or empty when it is not a weapon kill (fists, a vanilla trident, a bare projectile). */
    private Optional<ItemStack> weaponOf(EntityDamageByEntityEvent hit, Player killer, ItemStack held) {
        Entity damager = hit.getDamager();
        if (damager instanceof Trident trident) {
            // A thrown Rune trident remembers itself; a vanilla one is no weapon.
            return killer.equals(trident.getShooter())
                    ? Optional.ofNullable(shotWeapon.apply(trident)).filter(swordLike)
                    : Optional.empty();
        }
        if (damager instanceof AbstractArrow arrow) {
            if (!killer.equals(arrow.getShooter())) {
                return Optional.empty();
            }
            ItemStack bow = shotWeapon.apply(arrow);
            if (bow == null) {
                bow = arrow.getWeapon();
            }
            return Optional.of(bow != null ? bow : held);
        }
        if (damager instanceof Firework rocket) {
            // A Rune crossbow's rocket counts for that crossbow; any other rocket is no weapon kill.
            return killer.equals(rocket.getShooter())
                    ? Optional.ofNullable(shotWeapon.apply(rocket))
                    : Optional.empty();
        }
        if (damager.equals(killer)) {
            // A weapon copy (Turret, Allay) comes first: its weapon counts, never the item in the hand. Its
            // arrow-type damage (beam, Storm Bow lightning) counts even with an empty hand.
            ItemStack copy = copyWeapon.get();
            if (copy != null) {
                return isLaser(hit, killer) || swordLike.test(copy) ? Optional.of(copy) : Optional.empty();
            }
        }
        if (damager.equals(killer) && isLaser(hit, killer) && !held.getType().isAir()) {
            return Optional.of(held);
        }
        if (damager.equals(killer) && swordLike.test(held)) {
            return Optional.of(held);
        }
        return Optional.empty();
    }
}
