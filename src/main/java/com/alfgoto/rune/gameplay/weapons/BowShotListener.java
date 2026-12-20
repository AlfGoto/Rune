package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolStats;
import java.util.Optional;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Rune bows and crossbows (docs/jobs/combat-archery.md, "Base stats"): an arrow they shoot remembers its weapon and
 * hits for the weapon's damage times the draw (a full draw = the full damage). A vanilla bow or crossbow is left alone.
 */
public final class BowShotListener implements Listener {

    private final ItemRegistry items;
    private final ShotWeapon shots;

    public BowShotListener(ItemRegistry items, ShotWeapon shots) {
        this.items = items;
        this.shots = shots;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent event) {
        ItemStack weapon = event.getBow();
        if (weapon == null || !(event.getProjectile() instanceof AbstractArrow arrow)) {
            return;
        }
        Optional<ToolStats> stats = items.of(weapon).flatMap(items::toolStats);
        if (stats.isEmpty() || !stats.get().kind().isBowLike()) {
            return;
        }
        // A partial draw hits for a share of the full damage; a crossbow always shoots at full force.
        double force = stats.get().kind() == ToolKind.CROSSBOW ? 1.0 : Math.max(0, Math.min(1, event.getForce()));
        shots.remember(arrow, weapon, stats.get().damage() * force);
    }

    /** LOW: later damage changes (Runes) multiply this base. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof AbstractArrow arrow) {
            shots.damageOf(arrow).ifPresent(event::setDamage);
        }
    }
}
