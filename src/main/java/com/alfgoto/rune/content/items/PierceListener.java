package com.alfgoto.rune.content.items;

import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.weapons.Piercing;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Siege Crossbow: its bolts go through every mob in line (docs/jobs/combat-archery.md). Runs before Multishot (MONITOR),
 * so the extra bolts pierce too.
 */
final class PierceListener implements Listener {

    private final ActiveEffects effects;

    PierceListener(ActiveEffects effects) {
        this.effects = effects;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent event) {
        if (event.getEntity() instanceof Player player
                && event.getHand() == EquipmentSlot.HAND
                && event.getProjectile() instanceof AbstractArrow arrow) {
            Piercing.apply(arrow, effects.tool(player));
        }
    }
}
