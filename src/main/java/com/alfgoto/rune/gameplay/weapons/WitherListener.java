package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.combat.IgnoredMobs;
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
    private final WeaponCopies copies;

    public WitherListener(Withering withering, ActiveEffects effects, WeaponCopies copies, int seconds) {
        this.withering = withering;
        this.effects = effects;
        this.copies = copies;
        this.seconds = seconds;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof LivingEntity mob) || IgnoredMobs.isIgnored(mob)) {
            return;
        }
        Player player = attacker(event);
        if (player == null) {
            return;
        }
        // A weapon copy hit (Turret) withers with the copy's own effects and weapon, never the item in the hand.
        WeaponCopy copy = copies.hittingCopy();
        if (copy == null) {
            copy = copies.copyOfArrow(event.getDamager()); // an arrow a weapon copy shot (bow turret)
        }
        double percent = Stacking.total(Withering.WITHER, copy != null ? copy.sources() : effects.tool(player));
        if (percent > 0) {
            double total = event.getFinalDamage() * percent / 100.0;
            if (copy != null) {
                withering.wither(mob, player, total, seconds, copy.weapon());
            } else {
                withering.wither(mob, player, total, seconds);
            }
        }
    }

    /** The player behind a weapon hit: a melee hit, a laser shot or an arrow they shot; else null. */
    static Player attacker(EntityDamageByEntityEvent event) {
        if (event.getCause() == DamageCause.ENTITY_ATTACK && event.getDamager() instanceof Player p) {
            return p;
        }
        if (event.getCause() != DamageCause.PROJECTILE) {
            return null;
        }
        if (event.getDamager() instanceof Player p) {
            // a laser shot (wand, Laser Rune): arrow type, caused and delivered by the player
            return event.getDamageSource().getDamageType() == DamageType.ARROW ? p : null;
        }
        return event.getDamager() instanceof AbstractArrow arrow && arrow.getShooter() instanceof Player p ? p : null;
    }
}
