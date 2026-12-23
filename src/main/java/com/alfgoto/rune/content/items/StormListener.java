package com.alfgoto.rune.content.items;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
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
 * Storm armor effects. On a melee hit by a player: {@link StormArmorLineModule#MIGHT} raises the damage, and each
 * piece with {@link StormArmorLineModule#STRIKE} rolls its own chance of a lightning strike on the target. The strike
 * is plain damage (no real bolt: no fire, no converted mobs) plus the "storm_strike" visual preset.
 */
final class StormListener implements Listener {

    private final ActiveEffects effects;
    private final double lightningDamage;

    StormListener(ActiveEffects effects, double lightningDamage) {
        this.effects = effects;
        this.lightningDamage = lightningDamage;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void harderHits(EntityDamageByEntityEvent event) {
        if (!isMelee(event)) {
            return;
        }
        double percent = effects.total((Player) event.getDamager(), StormArmorLineModule.MIGHT);
        if (percent > 0) {
            event.setDamage(event.getDamage() * (1 + percent / 100));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void lightning(EntityDamageByEntityEvent event) {
        if (!isMelee(event) || !(event.getEntity() instanceof LivingEntity target) || target.isDead()) {
            return;
        }
        Player player = (Player) event.getDamager();
        for (double chance : effects.perPiece(player, StormArmorLineModule.STRIKE).values()) {
            if (chance > 0 && ThreadLocalRandom.current().nextDouble() * 100 < chance) {
                EffectUsedEvent.fire(player, StormArmorLineModule.STRIKE, target.getLocation(), List.of(), 0);
                // The melee hit just started the invulnerability window: reset it so the strike lands in full.
                target.setNoDamageTicks(0);
                target.damage(
                        lightningDamage,
                        DamageSource.builder(DamageType.LIGHTNING_BOLT)
                                .withCausingEntity(player)
                                .withDirectEntity(player) // Paper refuses a causing entity alone
                                .build());
                if (target.isDead()) {
                    return;
                }
            }
        }
    }

    private static boolean isMelee(EntityDamageByEntityEvent event) {
        return event.getCause() == DamageCause.ENTITY_ATTACK
                && event.getDamager() instanceof Player
                && event.getEntity() != event.getDamager();
    }
}
