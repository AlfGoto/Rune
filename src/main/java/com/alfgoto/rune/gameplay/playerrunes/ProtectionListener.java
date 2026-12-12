package com.alfgoto.rune.gameplay.playerrunes;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;

/** Reduces the damage a player takes from the causes of the Protection Runes they have. */
final class ProtectionListener implements Listener {

    private final ActiveEffects effects;

    ProtectionListener(ActiveEffects effects) {
        this.effects = effects;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        double percent = percentFor(effects.sources(player), event.getCause());
        if (percent > 0) {
            event.setDamage(event.getDamage() * (1 - percent / 100));
        }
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
