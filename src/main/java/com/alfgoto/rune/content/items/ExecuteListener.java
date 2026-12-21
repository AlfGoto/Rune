package com.alfgoto.rune.content.items;

import com.alfgoto.rune.gameplay.combat.IgnoredMobs;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import java.util.List;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;

/**
 * The Kingsblade Trait: a melee hit on a mob (never a player) that is already under the health threshold does more
 * damage. It is a multiplier, like every damage % (Q2). Health is read before the hit. A weapon copy hit (Turret,
 * Blade Orbit, Allay Squire) reads the copy's effects, never the held item (Q45).
 */
final class ExecuteListener implements Listener {

    /** Effect id of the Trait binding; its value is the extra damage in % (50 = x1.5). */
    static final String EXECUTE = "execute";

    private final ActiveEffects effects;
    private final WeaponCopies copies;
    private final double healthPercent;

    ExecuteListener(ActiveEffects effects, WeaponCopies copies, double healthPercent) {
        this.effects = effects;
        this.copies = copies;
        this.healthPercent = healthPercent;
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (event.getCause() != DamageCause.ENTITY_ATTACK
                || !(event.getDamager() instanceof Player player)
                || !(event.getEntity() instanceof Mob mob)
                || IgnoredMobs.isIgnored(mob)) {
            return;
        }
        var copy = copies.hittingCopy();
        double extra = Stacking.total(EXECUTE, copy != null ? copy.sources() : effects.tool(player));
        AttributeInstance maxHealth = mob.getAttribute(Attribute.MAX_HEALTH);
        if (extra <= 0 || maxHealth == null || mob.getHealth() >= maxHealth.getValue() * healthPercent / 100.0) {
            return;
        }
        event.setDamage(event.getDamage() * (1 + extra / 100.0));
        EffectUsedEvent.fire(player, EXECUTE, mob.getLocation().add(0, 1, 0), List.of(), 0);
    }
}
