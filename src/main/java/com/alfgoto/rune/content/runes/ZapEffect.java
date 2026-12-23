package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Zap (D19): one zap per armor piece per second, each with its own Rank. The four armor slots are four
 * Heartbeat subscriptions, {@link #PHASE_STEP} ticks apart. Not a Bukkit listener: the Heartbeat calls it.
 */
final class ZapEffect {

    static final int CYCLE_TICKS = 20;
    static final int PHASE_STEP = 5;

    private final double range;
    private final double damagePerRank;

    ZapEffect(double range, double damagePerRank) {
        this.range = range;
        this.damagePerRank = damagePerRank;
    }

    /** The Heartbeat phase of an armor slot: HEAD 0, CHEST 5, LEGS 10, FEET 15. */
    static int phase(EquipmentSlot slot) {
        int index = ActiveEffects.ARMOR_SLOTS.indexOf(slot);
        if (index < 0) {
            throw new IllegalArgumentException("not an armor slot: " + slot);
        }
        return index * PHASE_STEP;
    }

    /** Fires the zap of one piece, if it carries Zap and a target is near. */
    void zap(Player player, ActiveEffects effects, EquipmentSlot slot) {
        double rank = effects.perPiece(player, ZapModule.ID).getOrDefault(slot, 0.0);
        if (rank <= 0 || player.isDead()) {
            return;
        }
        List<ZapTargets.Candidate<LivingEntity>> candidates = new ArrayList<>();
        for (LivingEntity near : player.getWorld().getNearbyLivingEntities(player.getLocation(), range)) {
            double distance = near.getLocation().distanceSquared(player.getLocation());
            if (distance <= range * range) {
                candidates.add(new ZapTargets.Candidate<>(near, distance, ZapTargets.eligible(near, player)));
            }
        }
        ZapTargets.nearest(candidates).ifPresent(target -> {
            // The preset draws the arc from the player to the event center (the target).
            EffectUsedEvent.fire(player, ZapModule.ID, target.getEyeLocation(), List.of(), range);
            target.damage(
                    rank * damagePerRank,
                    DamageSource.builder(DamageType.LIGHTNING_BOLT)
                            .withCausingEntity(player)
                            .withDirectEntity(player) // Paper refuses a causing entity alone
                            .build());
        });
    }
}
