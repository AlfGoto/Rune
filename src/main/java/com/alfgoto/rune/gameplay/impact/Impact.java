package com.alfgoto.rune.gameplay.impact;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.zap.ZapTargets;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

/**
 * A crash into the ground (Ground Slam, later Dive Bomb): hurts the hostile mobs around and fires the look. Never
 * players or animals ({@link ZapTargets}), never a block broken.
 */
public final class Impact {

    private Impact() {}

    /**
     * Hurts every hostile mob within {@code radius} of {@code at}, as {@code player} (so the kill is theirs), then
     * fires {@link EffectUsedEvent} for {@code effectId}: path = {@code from} then {@code at} (the preset reads the
     * height of the fall from it), center = {@code at}, radius = {@code radius}.
     *
     * @return the mobs that were hit
     */
    public static List<LivingEntity> strike(
            Player player, String effectId, Location from, Location at, double radius, double damage) {
        List<LivingEntity> targets = ZapTargets.hostilesNear(at, radius, Integer.MAX_VALUE);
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
