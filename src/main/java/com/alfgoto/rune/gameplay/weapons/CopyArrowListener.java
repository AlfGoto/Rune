package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.zap.ZapTargets;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

/**
 * An arrow a weapon copy shot (bow turret, Arrow Rain) only hurts hostile mobs: never a player, a villager, a pet or a
 * passive mob in the way.
 */
final class CopyArrowListener implements Listener {

    private final WeaponCopies copies;

    CopyArrowListener(WeaponCopies copies) {
        this.copies = copies;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onArrowHit(EntityDamageByEntityEvent event) {
        if (copies.copyOfArrow(event.getDamager()) != null && !ZapTargets.isTarget(event.getEntity())) {
            event.setCancelled(true);
        }
    }
}
