package com.alfgoto.rune.gameplay.weapons;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

/**
 * An arrow a weapon copy shot only hurts what its copy may hurt ({@link WeaponCopy#mayHurt}). Bow turret and Allay
 * Marksman: hostile mobs only. Arrow Rain: every mob. Never a player.
 */
final class CopyArrowListener implements Listener {

    private final WeaponCopies copies;

    CopyArrowListener(WeaponCopies copies) {
        this.copies = copies;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onArrowHit(EntityDamageByEntityEvent event) {
        WeaponCopy copy = copies.copyOfArrow(event.getDamager());
        if (copy != null && !copy.mayHurt(event.getEntity())) {
            event.setCancelled(true);
        }
    }
}
