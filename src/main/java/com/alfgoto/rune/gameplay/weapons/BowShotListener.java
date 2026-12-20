package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolStats;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.Optional;
import org.bukkit.entity.AbstractArrow;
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
 */
public final class BowShotListener implements Listener {

    private final ItemRegistry items;
    private final ShotWeapon shots;
    private final ActiveEffects effects;

    public BowShotListener(ItemRegistry items, ShotWeapon shots, ActiveEffects effects) {
        this.items = items;
        this.effects = effects;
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
        double damage = stats.get().damage() * force;
        // Main-hand weapon only, same as melee (a bow shot from the offhand gets no Damage bonus).
        // The arrow carries the damage % of the weapon that shot it, so swapping weapons mid-flight changes nothing.
        if (event.getEntity() instanceof Player shooter && event.getHand() == EquipmentSlot.HAND) {
            damage = WeaponDamage.apply(damage, effects.tool(shooter));
        }
        shots.remember(arrow, damage);
    }

    /** LOW: later damage changes (Runes) multiply this base. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof AbstractArrow arrow) {
            shots.damageOf(arrow).ifPresent(event::setDamage);
        }
    }
}
