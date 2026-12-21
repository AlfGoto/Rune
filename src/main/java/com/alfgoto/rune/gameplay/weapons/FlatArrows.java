package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.AbstractArrow;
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
 * Arrows that never fall (Skypiercer, docs/jobs/combat-archery.md): the effect {@code arrow_no_gravity} turns gravity
 * off on the arrows of a shot from the main hand (Multishot's copies included) and of a weapon copy
 * ({@link WeaponCopies#shoot}). Gravity comes back when the arrow lands. An arrow that never falls could fly for ever,
 * so one still flying after the flight time is removed: one task per shot.
 */
public final class FlatArrows implements Listener {

    /** Effect id: any total above 0 turns gravity off. */
    public static final String EFFECT = "arrow_no_gravity";

    /** Far enough to reach the arrows of a shot, one tick after it. */
    private static final double SHOT_RADIUS = 16;

    private static final int SHOT_MAX_AGE_TICKS = 3;

    private final Plugin plugin;
    private final ActiveEffects effects;
    private final long flightTicks;
    /** On an arrow: gravity was turned off here. Copied with the arrow (Multishot). */
    private final NamespacedKey flatKey;

    FlatArrows(Plugin plugin, ActiveEffects effects, long flightTicks) {
        this.plugin = plugin;
        this.effects = effects;
        this.flightTicks = flightTicks;
        this.flatKey = new NamespacedKey(plugin, "flat_arrow");
    }

    /** Turns the gravity of {@code arrow} off when {@code sources} have the effect; true when it did. */
    boolean apply(AbstractArrow arrow, List<Stacking.Source> sources) {
        if (Stacking.total(EFFECT, sources) <= 0) {
            return false;
        }
        arrow.setGravity(false);
        arrow.getPersistentDataContainer().set(flatKey, PersistentDataType.BYTE, (byte) 1);
        return true;
    }

    /** Removes the arrows still flying after the flight time. They are not saved with their chunk either. */
    void watch(List<AbstractArrow> arrows) {
        arrows.forEach(arrow -> arrow.setPersistent(false));
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            for (AbstractArrow arrow : arrows) {
                // Gravity is back on an arrow that has landed: that one stays.
                if (arrow.isValid() && !arrow.hasGravity()) {
                    arrow.remove();
                }
            }
        }, flightTicks);
    }

    /** HIGH: before Multishot (MONITOR) copies the arrow. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player player)
                || event.getHand() != EquipmentSlot.HAND
                || !(event.getProjectile() instanceof AbstractArrow arrow)
                || !apply(arrow, effects.tool(player))) {
            return;
        }
        // Next tick: Multishot's copies exist and nothing has moved yet.
        plugin.getServer().getScheduler().runTask(plugin, () -> watch(shotArrows(player, arrow)));
    }

    /** The arrow of the shot and Multishot's copies of it. */
    private List<AbstractArrow> shotArrows(Player shooter, AbstractArrow base) {
        List<AbstractArrow> arrows = new ArrayList<>();
        arrows.add(base);
        for (AbstractArrow near : shooter.getWorld()
                .getNearbyEntitiesByType(AbstractArrow.class, shooter.getLocation(), SHOT_RADIUS)) {
            if (!near.equals(base)
                    && shooter.equals(near.getShooter())
                    && near.getTicksLived() <= SHOT_MAX_AGE_TICKS
                    && near.getPersistentDataContainer().has(flatKey)) {
                arrows.add(near);
            }
        }
        return arrows;
    }

    /** An arrow that has landed (or bounced off) falls like any other. A piercing one flies on, flat. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(ProjectileHitEvent event) {
        if (event.getEntity() instanceof AbstractArrow arrow
                && arrow.getPersistentDataContainer().has(flatKey)
                && (event.getHitBlock() != null || arrow.getPierceLevel() == 0)) {
            arrow.setGravity(true);
        }
    }
}
