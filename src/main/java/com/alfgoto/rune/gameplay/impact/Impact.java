package com.alfgoto.rune.gameplay.impact;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.zap.ZapTargets;
import java.util.List;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

/**
 * A crash into the ground (Ground Slam, Dive Bomb): hurts the mobs around and fires the look. The caller says which
 * mobs; never a block broken.
 */
public final class Impact {

    private Impact() {}

    /**
     * Hurts every mob that {@code hurts} allows within {@code radius} of {@code at}, as {@code player} (so the kill
     * is theirs), then
     * fires {@link EffectUsedEvent} for {@code effectId}: path = {@code from} then {@code at} (the preset reads the
     * height of the fall from it), center = {@code at}, radius = {@code radius}.
     *
     * @param hurts which living entities are hit ({@code ZapTargets::isTarget}: hostile mobs only,
     *     {@code LaserShot::isTarget}: every mob). It must never accept a player.
     * @return the mobs that were hit
     */
    public static List<LivingEntity> strike(
            Player player,
            String effectId,
            Location from,
            Location at,
            double radius,
            double damage,
            Predicate<Entity> hurts) {
        List<LivingEntity> targets = ZapTargets.within(
                at.getWorld().getNearbyEntities(at, radius, radius, radius, hurts).stream()
                        .map(LivingEntity.class::cast)
                        .toList(),
                entity -> entity.getLocation().distanceSquared(at),
                radius);
        if (damage > 0) {
            for (LivingEntity target : targets) {
                // Not a melee hit: the held weapon's Runes and Traits (Smite, Wither...) must not add to it.
                target.damage(damage, DamageSource.builder(DamageType.EXPLOSION)
                        .withCausingEntity(player)
                        .withDirectEntity(player)
                        .build());
            }
        }
        EffectUsedEvent.fireAlong(player, effectId, List.of(from, at), radius);
        return targets;
    }
}
