package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.runes.ActiveEffects;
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

    public WeaponDamageListener(ActiveEffects effects, WeaponCopies copies) {
        this.effects = effects;
        this.copies = copies;
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        // A weapon copy hit already carries its own damage % (WeaponCopy.hitDamage): never multiply it twice.
        if (copies.isCopyHit()) {
            return;
        }
        if (event.getDamager() instanceof Player player && event.getCause() == DamageCause.ENTITY_ATTACK) {
            event.setDamage(WeaponDamage.apply(event.getDamage(), effects.tool(player)));
        }
    }
}
