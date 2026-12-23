package com.alfgoto.rune.gameplay.playerrunes;

import com.alfgoto.rune.gameplay.agility.Mounts;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;

/**
 * Reduces the damage a player takes from the causes of the Protection Runes they have. While a player steers a mount,
 * their Feather Falling works on the mount instead of on them (docs/jobs/agility.md, "On a mount").
 */
final class ProtectionListener implements Listener {

    private final ActiveEffects effects;

    ProtectionListener(ActiveEffects effects) {
        this.effects = effects;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player) {
            List<Stacking.Source> sources = effects.sources(player);
            if (event.getCause() == DamageCause.FALL && Mounts.steeredBy(player).isPresent()) {
                sources = sources.stream().filter(source -> !isFeatherFalling(source)).toList();
            }
            reduce(event, sources);
        } else if (event.getCause() == DamageCause.FALL
                && event.getEntity() instanceof LivingEntity mount
                && !mount.getPassengers().isEmpty()
                && mount.getPassengers().getFirst() instanceof Player rider
                && Mounts.steeredBy(rider).isPresent()) {
            // Only Feather Falling moves to the mount: the other Protections stay on the player.
            reduce(event, effects.sources(rider).stream().filter(ProtectionListener::isFeatherFalling).toList());
        }
    }

    private static void reduce(EntityDamageEvent event, List<Stacking.Source> sources) {
        double percent = percentFor(sources, event.getCause());
        if (percent > 0) {
            event.setDamage(event.getDamage() * (1 - percent / 100));
        }
    }

    private static boolean isFeatherFalling(Stacking.Source source) {
        return source.effectId().equals(PlayerRuneIds.FEATHER_FALLING);
    }

    /** The reduction in percent for {@code cause} from {@code sources}, already clamped. */
    static double percentFor(List<Stacking.Source> sources, DamageCause cause) {
        double total = 0;
        for (Map.Entry<String, Set<DamageCause>> protection : Protections.causes().entrySet()) {
            if (protection.getValue().contains(cause)) {
                total += Stacking.total(protection.getKey(), sources);
            }
        }
        return Protections.clamp(total);
    }
}
