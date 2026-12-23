package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.HashSet;
import java.util.Set;
import org.bukkit.Tag;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

/**
 * Melee hits: the damage % that depends on the target (Smite, Bane of Arthropods, Backstab) multiplies the hit
 * ({@link WeaponDamage#AGAINST}). The other damage % is already in the hit: it is on the item
 * ({@link WeaponAttributes}). A shot is not handled here ({@link BowShotListener}).
 */
public final class WeaponDamageListener implements Listener {

    private final ActiveEffects effects;

    private final WeaponCopies copies;
    private final double backstabAngleDegrees;

    public WeaponDamageListener(ActiveEffects effects, WeaponCopies copies, double backstabAngleDegrees) {
        this.effects = effects;
        this.copies = copies;
        this.backstabAngleDegrees = backstabAngleDegrees;
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        WeaponCopy copy = copies.hittingCopy();
        if (copy != null) {
            // A copy hit already carries its damage % (WeaponCopy.hitDamage), but not the ones that depend on the mob.
            // No Backstab: a copy has no "behind".
            if (event.getCause() == DamageCause.ENTITY_ATTACK) {
                event.setDamage(WeaponDamage.applyAgainst(
                        event.getDamage(), copy.sources(), mobTypes(event.getEntityType())));
            }
            return;
        }
        if (event.getDamager() instanceof Player player && event.getCause() == DamageCause.ENTITY_ATTACK) {
            var typed = typesOf(event, player);
            event.setDamage(WeaponDamage.applyAgainst(event.getDamage(), effects.tool(player), typed));
        }
    }

    /** The damage % effects that count against this mob type (Smite, Bane of Arthropods). */
    static Set<String> mobTypes(EntityType type) {
        Set<String> typed = new HashSet<>();
        if (Tag.ENTITY_TYPES_SENSITIVE_TO_SMITE.isTagged(type)) {
            typed.add(WeaponDamage.SMITE);
        }
        if (Tag.ENTITY_TYPES_SENSITIVE_TO_BANE_OF_ARTHROPODS.isTagged(type)) {
            typed.add(WeaponDamage.BANE_OF_ARTHROPODS);
        }
        return typed;
    }

    /** Type- and direction-specific damage % effects (Smite, Bane of Arthropods and Backstab). */
    private Set<String> typesOf(EntityDamageByEntityEvent event, Player player) {
        Set<String> typed = mobTypes(event.getEntityType());
        if (event.getEntity() instanceof LivingEntity mob
                && WeaponDamage.isBehind(player.getLocation().getDirection(), mob.getLocation().getDirection(),
                        backstabAngleDegrees)) {
            typed.add(WeaponDamage.BACKSTAB);
        }
        return typed;
    }
}
