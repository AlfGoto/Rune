package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

/**
 * Homing: every arrow a Rune bow-like weapon shoots from the main hand (Multishot's extra arrows included) bends to
 * hit a hostile mob. A shot picks its targets one tick after it is fired (when Multishot has spawned its copies);
 * each arrow of the shot takes a different mob when there are enough. One {@code Heartbeat} beat steers all the
 * flying arrows of a player: no task per arrow.
 */
public final class HomingListener implements Listener {

    /** An arrow in flight and the mob it bends towards (null = straight). */
    private static final class Flight {
        final AbstractArrow arrow;
        LivingEntity target;

        Flight(AbstractArrow arrow, LivingEntity target) {
            this.arrow = arrow;
            this.target = target;
        }
    }

    /** Arrows spawned this close to the shooter, this young, belong to the shot. */
    private static final double SHOT_RADIUS = 4;

    private static final int SHOT_MAX_AGE_TICKS = 3;

    private final Plugin plugin;
    private final ItemRegistry items;
    private final ActiveEffects effects;
    private final HomingTargets targets;
    private final double turnDegreesPerTick;
    private final Map<UUID, List<Flight>> flights = new HashMap<>();

    public HomingListener(
            Plugin plugin,
            ItemRegistry items,
            ActiveEffects effects,
            HomingTargets targets,
            double turnDegreesPerTick) {
        this.plugin = plugin;
        this.items = items;
        this.effects = effects;
        this.targets = targets;
        this.turnDegreesPerTick = turnDegreesPerTick;
    }

    /** MONITOR: runs after the damage and Multishot listeners. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player shooter)
                || event.getHand() != EquipmentSlot.HAND
                || event.getBow() == null
                || !(event.getProjectile() instanceof AbstractArrow)) {
            return;
        }
        boolean bowLike = items.of(event.getBow())
                .flatMap(items::toolStats)
                .filter(stats -> stats.kind().isBowLike())
                .isPresent();
        if (bowLike && Homing.active(effects.tool(shooter))) {
            plugin.getServer().getScheduler().runTask(plugin, () -> pickTargets(shooter));
        }
    }

    private void pickTargets(Player shooter) {
        if (!shooter.isOnline()) {
            return;
        }
        track(shooter, shooter.getWorld()
                .getNearbyEntitiesByType(AbstractArrow.class, shooter.getLocation(), SHOT_RADIUS)
                .stream()
                .filter(arrow -> shooter.equals(arrow.getShooter())
                        && arrow.getTicksLived() <= SHOT_MAX_AGE_TICKS
                        && !arrow.isInBlock())
                .toList());
    }

    /**
     * Makes these arrows of {@code shooter} home (also arrows a weapon copy shot, like Arrow Rain's). The caller checks
     * that the weapon has Homing.
     */
    public void track(Player shooter, Collection<? extends AbstractArrow> arrows) {
        List<Flight> list = flights.computeIfAbsent(shooter.getUniqueId(), id -> new ArrayList<>());
        List<LivingEntity> claimed = new ArrayList<>();
        for (AbstractArrow arrow : arrows) {
            if (list.stream().anyMatch(f -> f.arrow.equals(arrow))) {
                continue;
            }
            LivingEntity target = pick(arrow, claimed);
            if (target != null) {
                claimed.add(target);
            }
            list.add(new Flight(arrow, target));
        }
    }

    private LivingEntity pick(AbstractArrow arrow, List<LivingEntity> claimed) {
        // An arrow has no range of its own: only the Homing range counts.
        return targets.pick(arrow.getLocation(), arrow.getVelocity(), Double.MAX_VALUE, claimed);
    }

    /** One beat for a player (every tick): steers each of their flying arrows. */
    public void tick(Player player) {
        List<Flight> list = flights.get(player.getUniqueId());
        if (list == null) {
            return;
        }
        list.removeIf(this::steer);
        if (list.isEmpty()) {
            flights.remove(player.getUniqueId());
        }
    }

    /** Steers one arrow; true when it is done (landed or gone). */
    private boolean steer(Flight flight) {
        AbstractArrow arrow = flight.arrow;
        if (!arrow.isValid() || arrow.isInBlock() || arrow.isOnGround()) {
            return true;
        }
        if (flight.target == null || !flight.target.isValid() || flight.target.isDead()) {
            flight.target = pick(arrow, List.of());
            if (flight.target == null) {
                return false;
            }
        }
        Vector goal = flight.target.getBoundingBox().getCenter();
        arrow.setVelocity(Homing.steer(arrow.getVelocity(), arrow.getLocation().toVector(), goal, turnDegreesPerTick));
        return false;
    }

    /** A piercing arrow stops homing at its first mob: it flies on in a straight line, never back to that mob. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(ProjectileHitEvent event) {
        if (event.getHitEntity() != null
                && event.getEntity() instanceof AbstractArrow arrow
                && arrow.getPierceLevel() > 0
                && arrow.getShooter() instanceof Player shooter) {
            List<Flight> list = flights.get(shooter.getUniqueId());
            if (list != null) {
                list.removeIf(flight -> flight.arrow.equals(arrow));
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        flights.remove(event.getPlayer().getUniqueId());
    }

    public void clear() {
        flights.clear();
    }
}
