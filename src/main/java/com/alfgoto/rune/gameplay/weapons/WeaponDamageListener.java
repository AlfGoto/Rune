package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.HashSet;
import java.util.Set;
import org.bukkit.Tag;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

/**
 * Melee hits: the damage % of the weapon in the main hand multiplies the hit ({@link WeaponDamage}). A shot is not
 * handled here: its arrow already carries the % of the weapon that shot it ({@link BowShotListener}).
 */
public final class WeaponDamageListener implements Listener {

    private final ActiveEffects effects;

    private final WeaponCopies copies;
    private final double backstabAngleDegrees;

    public WeaponDamageListener(ActiveEffects effects, WeaponCopies copies) {
        this(effects, copies, 60);
    }

    public WeaponDamageListener(ActiveEffects effects, WeaponCopies copies, double backstabAngleDegrees) {
        this.effects = effects;
        this.copies = copies;
        this.backstabAngleDegrees = backstabAngleDegrees;
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        // A weapon copy hit already carries its own damage % (WeaponCopy.hitDamage): never multiply it twice.
        if (copies.isCopyHit()) {
            return;
        }
        if (event.getDamager() instanceof Player player && event.getCause() == DamageCause.ENTITY_ATTACK) {
            event.setDamage(WeaponDamage.apply(event.getDamage(), effects.tool(player), typesOf(event, player)));
        }
    }

    /** The against-a-type effects the target is weak to (vanilla's Smite and Bane of Arthropods mob lists). */
    private Set<String> typesOf(EntityDamageByEntityEvent event, Player player) {
        Set<String> typed = new HashSet<>();
        if (Tag.ENTITY_TYPES_SENSITIVE_TO_SMITE.isTagged(event.getEntityType())) {
            typed.add(WeaponDamage.SMITE);
        }
        if (Tag.ENTITY_TYPES_SENSITIVE_TO_BANE_OF_ARTHROPODS.isTagged(event.getEntityType())) {
            typed.add(WeaponDamage.BANE_OF_ARTHROPODS);
        }
        if (event.getEntity() instanceof LivingEntity mob
                && WeaponDamage.isBehind(player.getLocation().getDirection(), mob.getLocation().getDirection(),
                        backstabAngleDegrees)) {
            typed.add(WeaponDamage.BACKSTAB);
        }
        return typed;
    }
}
