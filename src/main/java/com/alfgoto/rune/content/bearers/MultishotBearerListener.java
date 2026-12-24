package com.alfgoto.rune.content.bearers;

import com.alfgoto.rune.gameplay.bearers.RuneBearers;
import com.alfgoto.rune.gameplay.weapons.Multishot;
import com.alfgoto.rune.text.Text;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;

/**
 * A Multishot Bearer shoots Rank extra arrows in a round cone ({@link Multishot#cone}). Each copy has the damage of the
 * normal arrow, cannot be picked up, and only hurts players.
 */
final class MultishotBearerListener implements Listener {

    private static final NamespacedKey EXTRA = new NamespacedKey(Text.NAMESPACE, "bearer_extra_arrow");

    private final double stepDegrees;

    MultishotBearerListener(double stepDegrees) {
        this.stepDegrees = stepDegrees;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Mob bearer)
                || !RuneBearers.runeOf(bearer).filter(MultishotBearer.ID::equals).isPresent()
                || !(event.getProjectile() instanceof AbstractArrow base)) {
            return;
        }
        int extra = RuneBearers.rankOf(bearer);
        double degrees = Multishot.coneDegrees(extra, stepDegrees, 2);
        for (Vector velocity : Multishot.cone(base.getVelocity(), extra, degrees, Multishot.randomTurn())) {
            Entity entity = base.copy(base.getLocation());
            if (!(entity instanceof Projectile copy)) {
                entity.remove();
                continue;
            }
            copy.setVelocity(velocity);
            copy.setShooter(base.getShooter());
            if (copy instanceof AbstractArrow arrow) {
                arrow.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);
            }
            copy.getPersistentDataContainer().set(EXTRA, PersistentDataType.BYTE, (byte) 1);
        }
    }

    /** The extra arrows only hurt players. */
    @EventHandler(ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player)
                && event.getDamager().getPersistentDataContainer().has(EXTRA, PersistentDataType.BYTE)) {
            event.setCancelled(true);
        }
    }
}
