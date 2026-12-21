package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.gameplay.combat.IgnoredMobs;
import java.util.Collection;
import java.util.Comparator;
import java.util.Optional;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;

/** Who a Zap may hit (D19): a hostile mob, or a mob that attacks the player. Never players, never passive animals. */
final class ZapTargets {

    /** A candidate seen by the picker; plain data so the rule is testable without a server. */
    record Candidate<T>(T ref, double distanceSquared, boolean eligible) {}

    private ZapTargets() {}

    /** The closest eligible candidate. */
    static <T> Optional<T> nearest(Collection<Candidate<T>> candidates) {
        return candidates.stream()
                .filter(Candidate::eligible)
                .min(Comparator.comparingDouble(Candidate::distanceSquared))
                .map(Candidate::ref);
    }

    /** True for a living, non-player mob that is hostile or currently targets {@code player}. */
    static boolean eligible(LivingEntity entity, Player player) {
        if (entity instanceof Player || IgnoredMobs.isIgnored(entity) || entity.isDead() || !entity.isValid() || entity.isInvulnerable()) {
            return false;
        }
        return isTargetEligible(entity instanceof Enemy, entity instanceof Mob mob && player.equals(mob.getTarget()));
    }

    /** The pure rule: hostile or attacking the player. */
    static boolean isTargetEligible(boolean hostile, boolean targetsPlayer) {
        return hostile || targetsPlayer;
    }
}
