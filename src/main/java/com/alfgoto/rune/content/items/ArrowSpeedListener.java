package com.alfgoto.rune.content.items;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.weapons.CopyShotEvent;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Longbow: its arrows fly faster (docs/jobs/combat-archery.md). The Trait effect {@code arrow_speed} is a % (50 = x1.5).
 * Runs before Multishot (MONITOR), so the extra arrows copy the faster velocity. Damage never depends on the speed
 * (Rune bows set it themselves), so a faster arrow only flies flatter and farther.
 */
final class ArrowSpeedListener implements Listener {

    static final String EFFECT = "arrow_speed";

    private final ActiveEffects effects;

    ArrowSpeedListener(ActiveEffects effects) {
        this.effects = effects;
    }

    /** The velocity multiplier for a total of {@code percent} (50 gives 1.5), never below 0. */
    static double multiplier(double percent) {
        return Math.max(0, 1 + percent / 100);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player player)
                || event.getHand() != EquipmentSlot.HAND
                || !(event.getProjectile() instanceof AbstractArrow arrow)) {
            return;
        }
        speedUp(arrow, Stacking.total(EFFECT, effects.tool(player)));
    }

    /** An arrow a weapon copy shot (Turret, Allay Marksman) flies like the Longbow's own. */
    @EventHandler
    public void onCopyShot(CopyShotEvent event) {
        if (event.arrow() != null) {
            speedUp(event.arrow(), Stacking.total(EFFECT, event.copy().sources()));
        }
    }

    private static void speedUp(AbstractArrow arrow, double percent) {
        if (percent != 0) {
            arrow.setVelocity(arrow.getVelocity().multiply(multiplier(percent)));
        }
    }
}
