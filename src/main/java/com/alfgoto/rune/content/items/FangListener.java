package com.alfgoto.rune.content.items;

import com.alfgoto.rune.gameplay.combat.IgnoredMobs;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponCopy;
import com.alfgoto.rune.gameplay.weapons.Withering;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;

/**
 * The Fang Dagger Trait: a melee hit has {@link #FANG_CHANCE}% to make the mob take {@code percent}% of the hit again
 * over {@code seconds}. It uses the {@link Withering} service (same wound and look as the Wither Rune), with its own %.
 */
final class FangListener implements Listener {

    /** Effect id of the Trait binding; its value is the chance in %. */
    static final String FANG_CHANCE = "fang_wither";

    private final Withering withering;
    private final ActiveEffects effects;
    private final WeaponCopies copies;
    private final double percent;
    private final int seconds;

    FangListener(Withering withering, ActiveEffects effects, WeaponCopies copies, double percent, int seconds) {
        this.copies = copies;
        this.withering = withering;
        this.effects = effects;
        this.percent = percent;
        this.seconds = seconds;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (event.getCause() != DamageCause.ENTITY_ATTACK
                || !(event.getDamager() instanceof Player player)
                || !(event.getEntity() instanceof LivingEntity mob)
                || IgnoredMobs.isIgnored(mob)) {
            return;
        }
        WeaponCopy copy = copies.hittingCopy();
        double chance = Stacking.total(FANG_CHANCE, copy != null ? copy.sources() : effects.tool(player));
        if (chance > 0 && ThreadLocalRandom.current().nextDouble() * 100 < chance) {
            withering.wither(mob, player, event.getFinalDamage() * percent / 100.0, seconds);
        }
    }
}
