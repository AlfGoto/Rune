package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolStats;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.Optional;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/**
 * Rune bows and crossbows (docs/jobs/combat-archery.md, "Base stats"): an arrow they shoot remembers its damage and
 * hits for the weapon's damage times the draw (a full draw = the full damage). A vanilla bow or crossbow is left alone.
 *
 * <p>A firework rocket shot by a Rune crossbow keeps its vanilla explosion damage (stars, distance), times the weapon's
 * damage / the Iron Crossbow's base damage (docs/jobs/combat-archery/crossbow-fireworks.md).
 */
public final class BowShotListener implements Listener {

    private final ItemRegistry items;
    private final ShotWeapon shots;
    private final ActiveEffects effects;
    /** The crossbow damage at which a rocket deals its vanilla damage (the Iron Crossbow's base). */
    private final double rocketBase;

    public BowShotListener(ItemRegistry items, ShotWeapon shots, ActiveEffects effects, double rocketBase) {
        this.items = items;
        this.effects = effects;
        this.shots = shots;
        this.rocketBase = rocketBase;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent event) {
        ItemStack weapon = event.getBow();
        Entity projectile = event.getProjectile();
        if (weapon == null || !(projectile instanceof AbstractArrow || projectile instanceof Firework)) {
            return;
        }
        Optional<ToolStats> stats = items.of(weapon).flatMap(items::toolStats);
        if (stats.isEmpty() || !stats.get().kind().isBowLike()) {
            return;
        }
        // A partial draw hits for a share of the full damage; a crossbow always shoots at full force.
        double force = stats.get().kind() == ToolKind.CROSSBOW ? 1.0 : Math.max(0, Math.min(1, event.getForce()));
        // Main-hand weapon only, same as melee (a bow shot from the offhand gets no Damage bonus).
        // The arrow carries the damage % of the weapon that shot it, so swapping weapons mid-flight changes nothing.
        double damage = event.getEntity() instanceof Player shooter && event.getHand() == EquipmentSlot.HAND
                ? WeaponStats.of(stats.get(), effects.tool(shooter)).damage()
                : stats.get().damage();
        shots.remember(projectile, damage * force);
        if (projectile instanceof Firework rocket) {
            shots.rememberWeapon(rocket, weapon);
        }
    }

    /** LOW: later damage changes (Runes) multiply this base. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof AbstractArrow arrow) {
            shots.damageOf(arrow).ifPresent(event::setDamage);
        } else if (event.getDamager() instanceof Firework rocket
                // The shooter's own blast stays vanilla: their Runes never hurt them more.
                && !event.getEntity().equals(rocket.getShooter())) {
            shots.damageOf(rocket)
                    .ifPresent(damage -> event.setDamage(event.getDamage() * damage / rocketBase));
        }
    }
}
