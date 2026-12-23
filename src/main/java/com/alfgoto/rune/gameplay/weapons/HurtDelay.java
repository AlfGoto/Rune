package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.combat.IgnoredMobs;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;

/**
 * Every hit of a player counts on a mob (docs/jobs/combat-archery/every-hit-counts.md). After a hit, the game ignores
 * the next ones for half a second: fast weapons, Multishot, Zap and Turrets lost most of theirs. A hit of a player
 * now leaves no such delay on the mob.
 *
 * <p>The game sets the delay right <b>after</b> the damage event, to the mob's own maximum. So that maximum is 0 for
 * the rest of the tick (hits of the same tick count too), then normal again: lava, fire and other mobs keep the delay.
 */
final class HurtDelay implements Listener {

    /** Under this much attack bar, a swing is a weak click: it keeps the vanilla delay, so spamming gives nothing. */
    private static final double FULL_SWING = 0.9;

    private final WeaponCopies copies;
    private final SwingStrength swings;
    /** Runs a task on the next tick. */
    private final Consumer<Runnable> later;
    /** The normal maximum of the mobs that have none for the rest of this tick. */
    private final Map<Mob, Integer> open = new HashMap<>();

    HurtDelay(WeaponCopies copies, SwingStrength swings, Consumer<Runnable> later) {
        this.copies = copies;
        this.swings = swings;
        this.later = later;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Mob mob)
                || IgnoredMobs.isIgnored(mob)
                || !(event.getDamageSource().getCausingEntity() instanceof Player player)
                || isWeakSwing(event, player, mob)) {
            return;
        }
        mob.setNoDamageTicks(0);
        if (open.containsKey(mob)) {
            return;
        }
        if (open.isEmpty()) {
            later.accept(this::close);
        }
        open.put(mob, mob.getMaximumNoDamageTicks());
        mob.setMaximumNoDamageTicks(0);
    }

    private boolean isWeakSwing(EntityDamageEvent event, Player player, Mob mob) {
        return event.getCause() == DamageCause.ENTITY_ATTACK
                && !copies.isCopyHit()
                && swings.of(player, mob) <= FULL_SWING;
    }

    /** Gives every mob its normal delay back. */
    void close() {
        open.forEach(Mob::setMaximumNoDamageTicks);
        open.clear();
    }
}
