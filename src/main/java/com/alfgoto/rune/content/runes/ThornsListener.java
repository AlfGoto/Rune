package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Sound;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;

/**
 * Thorns (D46): plain Rune code, no enchantment on any item. A living attacker that melee-hits a player takes
 * 1-4 damage with a chance of 15% x level, like vanilla. Projectiles and thorns damage itself do not count. No
 * durability cost.
 */
final class ThornsListener implements Listener {

    private final ActiveEffects effects;
    private final double chancePerLevel;
    private final int minDamage;
    private final int maxDamage;

    ThornsListener(ActiveEffects effects, double chancePerLevel, int minDamage, int maxDamage) {
        this.effects = effects;
        this.chancePerLevel = chancePerLevel;
        this.minDamage = minDamage;
        this.maxDamage = Math.max(minDamage, maxDamage);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (event.getCause() != DamageCause.ENTITY_ATTACK
                || !(event.getEntity() instanceof Player player)
                || !(event.getDamager() instanceof LivingEntity attacker)
                || attacker.isDead()
                || event.getDamageSource().getDamageType() == DamageType.THORNS) {
            return;
        }
        int level = (int) Math.round(effects.total(player, ThornsModule.ID));
        if (level <= 0 || ThreadLocalRandom.current().nextDouble() >= chancePerLevel * level) {
            return;
        }
        int damage = ThreadLocalRandom.current().nextInt(minDamage, maxDamage + 1);
        attacker.damage(
                damage,
                DamageSource.builder(DamageType.THORNS)
                        .withCausingEntity(player)
                        .withDirectEntity(player) // Paper refuses a causing entity alone
                        .build());
        attacker.getWorld().playSound(attacker.getLocation(), Sound.ENCHANT_THORNS_HIT, 1f, 1f);
        EffectUsedEvent.fire(player, ThornsModule.ID, attacker.getLocation().add(0, 1, 0), List.of(), 0);
    }
}
