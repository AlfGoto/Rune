package com.alfgoto.rune.gameplay.agility;

import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.gameplay.playerrunes.Launches;
import com.destroystokyo.paper.event.player.PlayerElytraBoostEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * A faster player also glides faster (docs/jobs/agility/faster-gliding.md): +25% speed = 25% faster gliding.
 *
 * <p>Gliding itself sends <b>no velocity</b>: the player's gravity is raised by the bonus while they glide. The
 * player's own game computes the glide, and every part of vanilla elytra physics except gravity is proportional to
 * the velocity. So gravity x 1.25 gives the same flight path, flown 1.25 times faster: smooth, and it settles at a
 * stable speed (nothing is multiplied again each tick).
 *
 * <p>A rocket's push does not depend on gravity, so while one flies the velocity is set along the look. This is the
 * one place that does it, for vanilla rockets and for the gliding Dash ({@link #rocket}). Not during a launch
 * ({@link Launches}): the climb owns the velocity.
 */
public final class GlideSpeed implements Listener {

    static final String LAYER = "glide_speed";

    /** Vanilla's own +30% on the movement speed attribute: sprinting is not a speed bonus. */
    private static final NamespacedKey SPRINTING = NamespacedKey.minecraft("sprinting");

    /** A rocket pushing a glider. {@code factor}: 1 = a normal rocket, before the speed bonus. */
    private record Rocket(Firework firework, double factor) {}

    private final AttributeLayers layers;
    private final double rocketSpeed;
    private final Launches launches;
    private final Map<UUID, List<Rocket>> rockets = new HashMap<>();

    GlideSpeed(AttributeLayers layers, double rocketSpeed, Launches launches) {
        this.layers = layers;
        this.rocketSpeed = rocketSpeed;
        this.launches = launches;
    }

    /** The speed bonus of {@code player}, from every source but sprinting (0.25 = +25%). Never negative. */
    public static double bonus(Player player) {
        return AttributeLayers.bonus(player, Attribute.MOVEMENT_SPEED, SPRINTING);
    }

    /**
     * A rocket now pushes {@code player}: a normal one has {@code factor} 1, a stronger boost more. With several
     * rockets at once, the strongest counts.
     */
    public void rocket(Player player, Firework firework, double factor) {
        rockets.computeIfAbsent(player.getUniqueId(), id -> new ArrayList<>()).add(new Rocket(firework, factor));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onRocket(PlayerElytraBoostEvent event) {
        rocket(event.getPlayer(), event.getFirework(), 1);
    }

    /** One tick: the gravity of a glider, and the velocity while a rocket flies faster than a normal one. */
    public void tick(Player player) {
        if (!player.isGliding()) {
            clear(player);
            return;
        }
        double bonus = bonus(player);
        layers.set(player, Attribute.GRAVITY, LAYER, bonus, AttributeModifier.Operation.MULTIPLY_SCALAR_1);
        List<Rocket> flying = rockets.get(player.getUniqueId());
        if (flying == null) {
            return;
        }
        flying.removeIf(rocket -> !rocket.firework().isValid());
        if (flying.isEmpty()) {
            rockets.remove(player.getUniqueId());
            return;
        }
        double factor = flying.stream().mapToDouble(Rocket::factor).max().orElseThrow() * (1 + bonus);
        // A normal rocket with no bonus is left to vanilla.
        if (factor > 1 && !launches.climbing(player)) {
            player.setVelocity(player.getLocation().getDirection().multiply(factor * rocketSpeed));
        }
    }

    /** Back to vanilla: no rocket kept, normal gravity. */
    void clear(Player player) {
        rockets.remove(player.getUniqueId());
        layers.clear(player, Attribute.GRAVITY, LAYER);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        clear(event.getPlayer());
    }
}
