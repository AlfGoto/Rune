package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;

/**
 * The Wither Rune: a melee hit or an arrow of a player whose main-hand weapon has Wither makes the mob take
 * {@code percent}% of the damage it just took again over {@code seconds}. Each hit is its own wound ({@link Withering}).
 * An arrow counts the main-hand weapon at the moment it lands.
 */
public final class WitherListener implements Listener {

    private final Withering withering;
    private final ActiveEffects effects;
    private final int seconds;

    public WitherListener(Withering withering, ActiveEffects effects, int seconds) {
        this.withering = withering;
        this.effects = effects;
        this.seconds = seconds;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof LivingEntity mob)) {
            return;
        }
        Player player = null;
        if (event.getCause() == DamageCause.ENTITY_ATTACK && event.getDamager() instanceof Player p) {
            player = p;
        } else if (event.getCause() == DamageCause.PROJECTILE
                && event.getDamager() instanceof Player p
                && event.getDamageSource().getDamageType() == DamageType.ARROW) {
            player = p; // a laser shot (wand, Laser Rune): arrow type, caused and delivered by the player
        } else if (event.getCause() == DamageCause.PROJECTILE
                && event.getDamager() instanceof AbstractArrow arrow
                && arrow.getShooter() instanceof Player p) {
            player = p;
        }
        if (player == null) {
            return;
        }
        double percent = Stacking.total(Withering.WITHER, effects.tool(player));
        if (percent > 0) {
            withering.wither(mob, player, event.getFinalDamage() * percent / 100.0, seconds);
        }
    }
}
