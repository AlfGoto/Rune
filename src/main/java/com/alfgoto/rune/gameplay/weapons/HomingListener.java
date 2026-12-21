package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.zap.ZapTargets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityShootBowEvent;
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
    private final WeaponCopies copies;
    private final double coneDegrees;
    private final double range;
    private final double turnDegreesPerTick;
    private final Map<UUID, List<Flight>> flights = new HashMap<>();

    public HomingListener(
            Plugin plugin,
            ItemRegistry items,
            ActiveEffects effects,
            WeaponCopies copies,
            double coneDegrees,
            double range,
            double turnDegreesPerTick) {
        this.plugin = plugin;
        this.items = items;
        this.effects = effects;
        this.copies = copies;
        this.coneDegrees = coneDegrees;
        this.range = range;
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
        List<Flight> list = flights.computeIfAbsent(shooter.getUniqueId(), id -> new ArrayList<>());
        List<LivingEntity> claimed = new ArrayList<>();
        for (AbstractArrow arrow : shooter.getWorld()
                .getNearbyEntitiesByType(AbstractArrow.class, shooter.getLocation(), SHOT_RADIUS)) {
            if (!shooter.equals(arrow.getShooter())
                    || arrow.getTicksLived() > SHOT_MAX_AGE_TICKS
                    || arrow.isInBlock()
                    // An arrow a weapon copy shot homes with the copy's effects (track), not the held bow's.
                    || copies.copyOfArrow(arrow) != null
                    || list.stream().anyMatch(f -> f.arrow.equals(arrow))) {
                continue;
            }
            LivingEntity target = pick(arrow, claimed);
            if (target != null) {
                claimed.add(target);
            }
            list.add(new Flight(arrow, target));
        }
    }

    /**
     * Bends the arrows a weapon copy just shot for {@code owner}, when the copy's {@code sources} have Homing (a shot
     * of a copy fires no bow event). Each arrow takes a different mob when there are enough.
     */
    public void track(Player owner, List<? extends AbstractArrow> arrows, List<Stacking.Source> sources) {
        if (arrows.isEmpty() || !Homing.active(sources)) {
            return;
        }
        List<Flight> list = flights.computeIfAbsent(owner.getUniqueId(), id -> new ArrayList<>());
        List<LivingEntity> claimed = new ArrayList<>();
        for (AbstractArrow arrow : arrows) {
            LivingEntity target = pick(arrow, claimed);
            if (target != null) {
                claimed.add(target);
            }
            list.add(new Flight(arrow, target));
        }
    }

    private LivingEntity pick(AbstractArrow arrow, List<LivingEntity> claimed) {
        Location at = arrow.getLocation();
        List<LivingEntity> nearby = ZapTargets.hostilesNear(at, range, Integer.MAX_VALUE);
        return Homing.pick(
                at.toVector(),
                arrow.getVelocity(),
                nearby,
                mob -> mob.getBoundingBox().getCenter(),
                coneDegrees,
                range,
                mob -> lineOfSight(at, mob),
                claimed);
    }

    private static boolean lineOfSight(Location from, LivingEntity mob) {
        Vector to = mob.getBoundingBox().getCenter().subtract(from.toVector());
        double distance = to.length();
        if (distance < 1e-6) {
            return true;
        }
        return from.getWorld()
                        .rayTraceBlocks(from, to.normalize(), distance, FluidCollisionMode.NEVER, true)
                == null;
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

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        flights.remove(event.getPlayer().getUniqueId());
    }

    public void clear() {
        flights.clear();
    }
}
