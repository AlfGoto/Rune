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

/** The Blaze Sword Trait: a melee hit sets the mob on fire for {@link #BURN_SECONDS} seconds (never shortens a fire). */
final class BlazeListener implements Listener {

    /** Effect id of the Trait binding; its value is the burn time in seconds. */
    static final String BURN_SECONDS = "blaze_burn";

    private final ActiveEffects effects;

    BlazeListener(ActiveEffects effects) {
        this.effects = effects;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (event.getCause() != DamageCause.ENTITY_ATTACK
                || !(event.getDamager() instanceof Player player)
                || !(event.getEntity() instanceof LivingEntity mob)) {
            return;
        }
        double seconds = Stacking.total(BURN_SECONDS, effects.tool(player));
        if (seconds > 0) {
            mob.setFireTicks(Math.max(mob.getFireTicks(), (int) Math.round(seconds * 20)));
        }
    }
}
