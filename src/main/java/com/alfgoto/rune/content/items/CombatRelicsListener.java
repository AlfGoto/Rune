package com.alfgoto.rune.content.items;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * The Traits of the Combat Relics, read from the weapon in the main hand on a melee hit on a mob (never a player):
 * <ul>
 *   <li>Wither Blade: the vanilla Wither effect for the Trait's seconds, at a configured level.</li>
 *   <li>Warden's Fang: the hit deals extra damage of the Trait's % of the mob's max health. It is added at HIGHEST
 *       priority, after the damage % Runes and every HIGH listener (Storm, Gale), so Runes never multiply it. It is scaled by the attack cooldown
 *       (small decision), so spamming clicks gives nothing.</li>
 * </ul>
 */
final class CombatRelicsListener implements Listener {

    static final String WITHER_SECONDS = "wither_blade_seconds";
    static final String MAX_HEALTH_PERCENT = "max_health_percent";

    private final ActiveEffects effects;
    private final int witherLevel;

    CombatRelicsListener(ActiveEffects effects, int witherLevel) {
        this.effects = effects;
        this.witherLevel = Math.max(1, witherLevel);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onFang(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)
                || !(event.getEntity() instanceof Mob mob)
                || event.getCause() != DamageCause.ENTITY_ATTACK) {
            return;
        }
        double percent = Stacking.total(MAX_HEALTH_PERCENT, effects.tool(player));
        AttributeInstance maxHealth = mob.getAttribute(Attribute.MAX_HEALTH);
        if (percent <= 0 || maxHealth == null) {
            return;
        }
        double strength = Math.max(0, Math.min(1, player.getAttackCooldown()));
        event.setDamage(event.getDamage() + maxHealth.getValue() * percent / 100.0 * strength);
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onWither(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)
                || !(event.getEntity() instanceof Mob mob)
                || event.getCause() != DamageCause.ENTITY_ATTACK) {
            return;
        }
        double seconds = Stacking.total(WITHER_SECONDS, effects.tool(player));
        if (seconds > 0) {
            mob.addPotionEffect(
                    new PotionEffect(PotionEffectType.WITHER, (int) Math.round(seconds * 20), witherLevel - 1));
        }
    }
}
