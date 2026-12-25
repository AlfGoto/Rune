package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ToolStats;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.Optional;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.util.Vector;

/**
 * Multishot: when a player shoots a Rune bow-like weapon from the main hand, N extra copies of the projectile (arrow,
 * bolt or firework rocket) fly in a round cone around it. A copy keeps everything the base one has (the damage with
 * Damage % included, crit, fire, tipped effects; a rocket its stars, flight duration and crossbow). An extra arrow
 * cannot be picked up, so the extra shots never make free ammo. Runs after {@link BowShotListener}.
 */
public final class MultishotListener implements Listener {

    private final ItemRegistry items;
    private final ActiveEffects effects;
    private final RocketVolley volley;
    private final double stepDegrees;

    public MultishotListener(ItemRegistry items, ActiveEffects effects, RocketVolley volley, double stepDegrees) {
        this.items = items;
        this.effects = effects;
        this.volley = volley;
        this.stepDegrees = stepDegrees;
    }

    /** MONITOR: after {@link BowShotListener} (HIGH) has put the damage on the projectile, so the copies carry it. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player shooter)
                || event.getHand() != EquipmentSlot.HAND
                || event.getBow() == null
                || !(event.getProjectile() instanceof Projectile base)
                || !(base instanceof AbstractArrow || base instanceof Firework)) {
            return;
        }
        boolean bowLike = items.of(event.getBow())
                .flatMap(items::toolStats)
                .filter(stats -> stats.kind().isBowLike())
                .isPresent();
        if (!bowLike) {
            return;
        }
        int extra = Multishot.extra(effects.tool(shooter));
        if (extra > 0 && base instanceof Firework rocket) {
            volley.start(rocket);
        }
        double degrees = Multishot.coneDegrees(extra, stepDegrees, 2);
        Multishot.cone(base.getVelocity(), extra, degrees, Multishot.randomTurn())
                .forEach(velocity -> spawnCopy(base, velocity));
    }

    /** Copies the arrow (same damage and effects), aims it, and forbids pickup. Shared with the Rune Bearers. */
    public static Optional<Projectile> spawnCopy(Projectile base, Vector velocity) {
        Entity entity = base.copy(base.getLocation());
        if (!(entity instanceof Projectile copy)) {
            entity.remove();
            return Optional.empty();
        }
        copy.setVelocity(velocity);
        copy.setShooter(base.getShooter());
        if (copy instanceof AbstractArrow arrow) {
            arrow.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);
        }
        return Optional.of(copy);
    }
}
