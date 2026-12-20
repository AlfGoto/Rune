package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ToolStats;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.util.Vector;

/**
 * Multishot: when a player shoots a Rune bow-like weapon from the main hand, N extra copies of the arrow fly with a
 * small spread. A copy keeps everything the base arrow has (the damage with Damage % included, crit, fire, tipped
 * effects); it cannot be picked up, so the extra shots never make free arrows. Runs after {@link BowShotListener}.
 */
public final class MultishotListener implements Listener {

    private final ItemRegistry items;
    private final ActiveEffects effects;
    private final double stepDegrees;
    private final double pitchJitterDegrees;

    public MultishotListener(
            ItemRegistry items, ActiveEffects effects, double stepDegrees, double pitchJitterDegrees) {
        this.items = items;
        this.effects = effects;
        this.stepDegrees = stepDegrees;
        this.pitchJitterDegrees = pitchJitterDegrees;
    }

    /** MONITOR: after {@link BowShotListener} (HIGH) has put the damage on the arrow, so the copies carry it. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player shooter)
                || event.getHand() != EquipmentSlot.HAND
                || event.getBow() == null
                || !(event.getProjectile() instanceof AbstractArrow arrow)) {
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
        for (int i = 0; i < extra; i++) {
            spawnCopy(arrow, Multishot.yawOffset(i, stepDegrees));
        }
    }

    private void spawnCopy(AbstractArrow base, double yawDegrees) {
        Entity copy = base.copy(base.getLocation());
        if (!(copy instanceof AbstractArrow arrow)) {
            copy.remove();
            return;
        }
        double pitch = (ThreadLocalRandom.current().nextDouble() * 2 - 1) * pitchJitterDegrees;
        Vector velocity = base.getVelocity().clone();
        Vector side = velocity.clone().crossProduct(new Vector(0, 1, 0));
        velocity.rotateAroundY(Math.toRadians(yawDegrees));
        if (side.lengthSquared() > 1e-9) {
            velocity.rotateAroundAxis(side.normalize(), Math.toRadians(pitch));
        }
        arrow.setVelocity(velocity);
        arrow.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);
        arrow.setShooter(base.getShooter());
    }
}
