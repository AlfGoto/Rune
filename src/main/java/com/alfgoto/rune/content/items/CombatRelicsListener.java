package com.alfgoto.rune.content.items;

import com.alfgoto.rune.gameplay.combat.IgnoredMobs;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.weapons.SwingStrength;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponCopy;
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
 * The Trait of Warden's Fang (the Wither Blade's wither is the Wither Rune's, done by {@code WitherListener}), read from the weapon in the main hand on a melee hit on a mob (never a player):
 * <ul>
 *   <li>Warden's Fang: the hit deals extra damage of the Trait's % of the mob's max health. It is added at HIGHEST
 *       priority, after the damage % Runes and every HIGH listener (Storm, Gale), so Runes never multiply it. It is scaled by the attack cooldown
 *       (small decision), so spamming clicks gives nothing. A weapon copy hit (Turret, Blade Orbit) always gets full strength: it
 *       hits on its own clock, not the owner's swing.</li>
 * </ul>
 */
final class CombatRelicsListener implements Listener {

    static final String MAX_HEALTH_PERCENT = "max_health_percent";

    private final ActiveEffects effects;
    private final WeaponCopies copies;
    private final SwingStrength swings;

    CombatRelicsListener(ActiveEffects effects, WeaponCopies copies, SwingStrength swings) {
        this.swings = swings;
        this.effects = effects;
        this.copies = copies;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onFang(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)
                || !(event.getEntity() instanceof Mob mob)
                || IgnoredMobs.isIgnored(mob)
                || event.getCause() != DamageCause.ENTITY_ATTACK) {
            return;
        }
        WeaponCopy copy = copies.hittingCopy();
        double percent = Stacking.total(MAX_HEALTH_PERCENT, copy != null ? copy.sources() : effects.tool(player));
        AttributeInstance maxHealth = mob.getAttribute(Attribute.MAX_HEALTH);
        if (percent <= 0 || maxHealth == null) {
            return;
        }
        double strength = copy != null ? 1 : swings.of(player, mob);
        event.setDamage(event.getDamage() + maxHealth.getValue() * percent / 100.0 * strength);
    }
}
