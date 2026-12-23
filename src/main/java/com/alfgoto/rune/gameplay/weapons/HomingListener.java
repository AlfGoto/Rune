package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Firework;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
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
 * Homing: every arrow, bolt or firework rocket a Rune bow-like weapon shoots from the main hand (Multishot's extra
 * ones included) bends to hit a hostile mob. A shot picks its targets one tick after it is fired (when Multishot has
 * spawned its copies); each projectile of the shot takes a different mob when there are enough. One
 * {@code Heartbeat} beat steers everything a player has in flight: no task per projectile.
 */
public final class HomingListener implements Listener {

    /** An arrow or rocket in flight and the mob it bends towards (null = straight). */
    private static final class Flight {
        final Projectile projectile;
        LivingEntity target;

        Flight(Projectile projectile, LivingEntity target) {
            this.projectile = projectile;
            this.target = target;
        }
    }

    /** Projectiles spawned this close to the shooter, this young, belong to the shot. */
    private static final double SHOT_RADIUS = 4;

    private static final int SHOT_MAX_AGE_TICKS = 3;

    private final Plugin plugin;
    private final ItemRegistry items;
    private final ActiveEffects effects;
    private final WeaponCopies copies;
    private final HomingTargets targets;
    private final ShotWeapon shots;
    private final double turnDegreesPerTick;
    private final Map<UUID, List<Flight>> flights = new HashMap<>();

    public HomingListener(
            Plugin plugin,
            ItemRegistry items,
            ActiveEffects effects,
            WeaponCopies copies,
            HomingTargets targets,
            ShotWeapon shots,
            double turnDegreesPerTick) {
        this.plugin = plugin;
        this.items = items;
        this.effects = effects;
        this.copies = copies;
        this.targets = targets;
        this.shots = shots;
        this.turnDegreesPerTick = turnDegreesPerTick;
    }

    /** MONITOR: runs after the damage and Multishot listeners. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player shooter)
                || event.getHand() != EquipmentSlot.HAND
                || event.getBow() == null
                || !(event.getProjectile() instanceof AbstractArrow || event.getProjectile() instanceof Firework)) {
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
        for (Projectile shot : shooter.getWorld()
                .getNearbyEntitiesByType(Projectile.class, shooter.getLocation(), SHOT_RADIUS)) {
            if (!shooter.equals(shot.getShooter())
                    || shot.getTicksLived() > SHOT_MAX_AGE_TICKS
                    || !canSteer(shot)
                    || list.stream().anyMatch(f -> f.projectile.equals(shot))) {
                continue;
            }
            LivingEntity target = pick(shot, claimed);
            if (target != null) {
                claimed.add(target);
            }
            list.add(new Flight(shot, target));
        }
    }

    /** A flying arrow or bolt, or a Rune crossbow's rocket (never a boost rocket or one placed by hand). */
    private boolean canSteer(Projectile shot) {
        // A weapon copy's shot never takes the held bow's Homing (its arrows use track, its rockets fly straight).
        if (copies.copyOfArrow(shot) != null) {
            return false;
        }
        if (shot instanceof AbstractArrow arrow) {
            return !arrow.isInBlock();
        }
        return shot instanceof Firework && shots.weaponOf(shot).isPresent();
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

    private LivingEntity pick(Projectile projectile, List<LivingEntity> claimed) {
        // An arrow or rocket has no range here: only the Homing range counts.
        return targets.pick(projectile.getLocation(), projectile.getVelocity(), Double.MAX_VALUE, claimed);
    }

    /** One beat for a player (every tick): steers each of their flying arrows and rockets. */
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

    /** Steers one projectile; true when it is done (landed, exploded or gone). */
    private boolean steer(Flight flight) {
        Projectile projectile = flight.projectile;
        if (!projectile.isValid()
                || projectile instanceof AbstractArrow arrow && (arrow.isInBlock() || arrow.isOnGround())) {
            return true;
        }
        if (flight.target == null || !flight.target.isValid() || flight.target.isDead()) {
            flight.target = pick(projectile, List.of());
            if (flight.target == null) {
                return false;
            }
        }
        Vector goal = flight.target.getBoundingBox().getCenter();
        projectile.setVelocity(Homing.steer(
                projectile.getVelocity(), projectile.getLocation().toVector(), goal, turnDegreesPerTick));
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
                list.removeIf(flight -> flight.projectile.equals(arrow));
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
