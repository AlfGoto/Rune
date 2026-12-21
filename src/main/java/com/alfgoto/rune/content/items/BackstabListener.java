package com.alfgoto.rune.content.items;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.util.Vector;

/**
 * The Shadow Dagger Trait: a melee hit from behind does {@link #BACKSTAB}% more damage (100 = x2). "Behind" = the
 * player looks the way the mob faces, within {@code angle} degrees (horizontal). Runs after the damage % pipeline
 * ({@code WeaponDamageListener}, NORMAL), so it multiplies on top of it.
 */
final class BackstabListener implements Listener {

    /** Effect id of the Trait binding; its value is the extra damage in %. */
    static final String BACKSTAB = "backstab";

    private final ActiveEffects effects;
    private final double minDot;

    BackstabListener(ActiveEffects effects, double angleDegrees) {
        this.effects = effects;
        this.minDot = Math.cos(Math.toRadians(angleDegrees));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (event.getCause() != DamageCause.ENTITY_ATTACK
                || !(event.getDamager() instanceof Player player)
                || !(event.getEntity() instanceof LivingEntity mob)) {
            return;
        }
        double extra = Stacking.total(BACKSTAB, effects.tool(player));
        if (extra > 0 && isBehind(player.getLocation().getDirection(), mob.getLocation().getDirection())) {
            event.setDamage(event.getDamage() * (1 + extra / 100.0));
        }
    }

    /** True when both horizontal directions point the same way, within the configured angle. */
    boolean isBehind(Vector attackerLook, Vector mobFacing) {
        Vector a = new Vector(attackerLook.getX(), 0, attackerLook.getZ());
        Vector m = new Vector(mobFacing.getX(), 0, mobFacing.getZ());
        if (a.lengthSquared() < 1e-6 || m.lengthSquared() < 1e-6) {
            return false;
        }
        return a.normalize().dot(m.normalize()) >= minDot;
    }
}
