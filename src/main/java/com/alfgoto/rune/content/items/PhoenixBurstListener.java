package com.alfgoto.rune.content.items;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Allay;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * Phoenix Bow: an arrow it shoots remembers it is a Phoenix arrow. Where it lands, every mob within the radius burns
 * (docs/jobs/combat-archery.md). Only mobs are lit: no fire block is placed, so the world never burns. Multishot
 * arrows are copies of the arrow, so they carry the mark and burst too.
 */
final class PhoenixBurstListener implements Listener {

    /** The Trait effect (an on/off flag) and the look preset. */
    static final String EFFECT_ID = "phoenix_burst";

    private final NamespacedKey markKey;
    private final ActiveEffects effects;
    private final double radius;
    private final int burnTicks;

    PhoenixBurstListener(Plugin plugin, ActiveEffects effects, double radius, int burnTicks) {
        this.markKey = new NamespacedKey(plugin, "phoenix_arrow");
        this.effects = effects;
        this.radius = radius;
        this.burnTicks = burnTicks;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player player)
                || event.getHand() != EquipmentSlot.HAND
                || !(event.getProjectile() instanceof AbstractArrow arrow)
                || Stacking.total(EFFECT_ID, effects.tool(player)) <= 0) {
            return;
        }
        arrow.getPersistentDataContainer().set(markKey, PersistentDataType.BYTE, (byte) 1);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onLand(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof AbstractArrow arrow)
                || !arrow.getPersistentDataContainer().has(markKey)
                || !(arrow.getShooter() instanceof Player player)) {
            return;
        }
        // One burst per arrow, even if it is hit twice (a pierce).
        arrow.getPersistentDataContainer().remove(markKey);
        burst(player, event.getHitEntity() != null ? event.getHitEntity().getLocation() : arrow.getLocation());
    }

    /** Sets every mob within the radius of {@code at} on fire. Returns them. */
    List<Mob> burst(Player player, Location at) {
        EffectUsedEvent.fire(player, EFFECT_ID, at, List.of(), radius);
        List<Mob> burned = at.getWorld().getNearbyEntities(at, radius, radius, radius).stream()
                .filter(entity -> entity instanceof Mob && !(entity instanceof Allay))
                .filter(entity -> entity.getLocation().distanceSquared(at) <= radius * radius)
                .map(entity -> (Mob) entity)
                .toList();
        for (Mob mob : burned) {
            mob.setFireTicks(Math.max(mob.getFireTicks(), burnTicks));
        }
        return burned;
    }
}
