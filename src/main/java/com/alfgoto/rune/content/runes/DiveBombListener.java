package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.gameplay.impact.Impact;
import com.alfgoto.rune.gameplay.weapons.LaserShot;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.ToDoubleFunction;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

/**
 * Dive Bomb (docs/jobs/agility.md): gliding into the ground fast makes an explosion ({@link Impact}), and that
 * landing gives no fall or crash damage. It hurts every mob, passive ones too, never a player. Any wings count: it only reads {@link Player#isGliding()}.
 *
 * <p>The speed is how far each move of a glide goes (the server does not know the velocity of a player). The move
 * that hits the ground is cut short by the ground, so the fastest of the last moves counts. A landing is seen on
 * that move, when the wings close, or from its damage, whichever comes first.
 */
final class DiveBombListener implements Listener {

    static final String ID = "dive_bomb";

    /** How many of the last moves of a glide give the landing speed. */
    private static final int SAMPLES = 3;
    /** Ticks without a gliding move before the speed is forgotten. */
    static final int STALE_TICKS = 5;
    /** Ticks after an explosion with no fall or crash damage, and no second explosion. */
    static final int SHIELD_TICKS = 10;

    /** Just under half the width of a player, so a wall they touch is not ground. */
    private static final double HALF_WIDTH = 0.29;
    /** How far under the feet the ground may be to touch it. */
    private static final double TOUCH = 0.05;

    private static final class Dive {
        final double[] speeds = new double[SAMPLES];
        int next;
        int stale;
        int shield;

        void add(double speed) {
            speeds[next] = speed;
            next = (next + 1) % SAMPLES;
            stale = 0;
        }

        double speed() {
            double fastest = 0;
            for (double speed : speeds) {
                fastest = Math.max(fastest, speed);
            }
            return fastest;
        }
    }

    private final ToDoubleFunction<Player> damage;
    private final DiveBombRules rules;
    private final Map<UUID, Dive> dives = new HashMap<>();

    /** @param damage the stacked Dive Bomb value of a player (0 without the Rune) */
    DiveBombListener(ToDoubleFunction<Player> damage, DiveBombRules rules) {
        this.damage = damage;
        this.rules = rules;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        Location from = event.getFrom();
        Location to = event.getTo();
        if (!player.isGliding() || from.getWorld() != to.getWorld()) {
            return;
        }
        double speed = from.distance(to);
        if (speed <= 0 || touchesGround(from)) {
            return; // Only the head turned, or sliding: only the first touch after the air is a landing.
        }
        Dive dive = dives.computeIfAbsent(player.getUniqueId(), id -> new Dive());
        if (dive.shield > 0) {
            return;
        }
        dive.add(speed);
        if (touchesGround(to)) {
            explode(player, dive, to);
        }
    }

    /** The wings close on the ground: the landing, if no move showed it. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGlide(EntityToggleGlideEvent event) {
        if (!event.isGliding() && event.getEntity() instanceof Player player) {
            Dive dive = dives.get(player.getUniqueId());
            if (dive != null && dive.shield == 0 && touchesGround(player.getLocation())) {
                explode(player, dive, player.getLocation());
            }
        }
    }

    /** No damage from a landing that explodes. Hitting a wall in the air is not a landing: it still hurts. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        var cause = event.getCause();
        boolean fall = cause == EntityDamageEvent.DamageCause.FALL;
        if (!(fall || cause == EntityDamageEvent.DamageCause.FLY_INTO_WALL)
                || !(event.getEntity() instanceof Player player)) {
            return;
        }
        Dive dive = dives.get(player.getUniqueId());
        if (dive == null) {
            return;
        }
        if ((fall || touchesGround(player.getLocation()))
                && (dive.shield > 0 || explode(player, dive, player.getLocation()))) {
            event.setCancelled(true);
        }
    }

    /** One tick: forgets an old glide, and counts the shield down. */
    void tick(Player player) {
        Dive dive = dives.get(player.getUniqueId());
        if (dive == null) {
            return;
        }
        if (dive.shield > 0 ? --dive.shield == 0 : ++dive.stale > STALE_TICKS) {
            dives.remove(player.getUniqueId());
        }
    }

    /** The explosion of a landing at {@code at}, if the player has the Rune and was fast enough. */
    private boolean explode(Player player, Dive dive, Location at) {
        // The Rune is read at landing: a helmet taken off on the way down does nothing.
        double value = damage.applyAsDouble(player);
        if (value <= 0 || !rules.fastEnough(dive.speed()) || player.isInWater() || player.isInLava()) {
            return false;
        }
        dive.shield = SHIELD_TICKS;
        player.setFallDistance(0);
        Impact.strike(player, ID, at, at, rules.radius(value), value, LaserShot::isTarget);
        return true;
    }

    private static boolean touchesGround(Location feet) {
        World world = feet.getWorld();
        int y = (int) Math.floor(feet.getY() - TOUCH);
        for (double x : new double[] {-HALF_WIDTH, HALF_WIDTH}) {
            for (double z : new double[] {-HALF_WIDTH, HALF_WIDTH}) {
                int blockX = (int) Math.floor(feet.getX() + x);
                int blockZ = (int) Math.floor(feet.getZ() + z);
                if (world.getBlockAt(blockX, y, blockZ).getType().isSolid()) {
                    return true;
                }
            }
        }
        return false;
    }

    /** A teleport ends the glide being watched: no explosion on the other side. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        dives.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        dives.remove(event.getEntity().getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        dives.remove(event.getPlayer().getUniqueId());
    }
}
