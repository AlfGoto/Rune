package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.effects.Stacking;
import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.jspecify.annotations.Nullable;

/**
 * A damage % that is on the <b>player</b>, not on a weapon (docs/services/player-damage.md). It multiplies every weapon
 * hit of that player, like every damage % ({@link WeaponDamage}): melee, arrows, bolts, rockets, tridents, lasers and
 * weapon copies. It is read once, on the damage event, so a hit can never get it twice. A weapon's own damage % stays
 * on the weapon ({@link WeaponStats}).
 */
public final class PlayerDamage implements Listener {

    private final List<ToDoubleFunction<Player>> percents = new ArrayList<>();

    /** Adds a damage % read on each hit (50 = x1.5, -10 = x0.9, 0 = nothing). */
    public void add(ToDoubleFunction<Player> percent) {
        percents.add(percent);
    }

    /** NORMAL: after a shot's base damage (LOW), before a Relic's flat extra (HIGHEST), which no % multiplies. */
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        Player player = attacker(event);
        if (player == null) {
            return;
        }
        List<Stacking.Source> sources = percents.stream()
                .map(percent -> new Stacking.Source(WeaponDamage.DAMAGE, percent.applyAsDouble(player)))
                .filter(source -> source.value() != 0)
                .toList();
        if (!sources.isEmpty()) {
            event.setDamage(WeaponDamage.apply(event.getDamage(), sources));
        }
    }

    /**
     * The player whose weapon made this hit, or null: a Rune that hurts by itself (Zap, a crash, Thorns), a wound or a
     * player hurting themselves is no weapon hit.
     */
    public static @Nullable Player attacker(EntityDamageByEntityEvent event) {
        Entity damager = event.getDamager();
        Player player = null;
        if (damager instanceof Player direct) {
            // Melee and weapon copy hits are a player attack; lasers and arrow strikes are an arrow's damage.
            DamageType type = event.getDamageSource().getDamageType();
            if (type == DamageType.PLAYER_ATTACK
                    || type == DamageType.ARROW
                    || type == DamageType.MACE_SMASH
                    || type == DamageType.SPEAR) {
                player = direct;
            }
        } else if ((damager instanceof AbstractArrow || damager instanceof Firework)
                && ((Projectile) damager).getShooter() instanceof Player shooter) {
            player = shooter;
        }
        return player == null || player.equals(event.getEntity()) ? null : player;
    }
}
