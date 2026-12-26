package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.impact.Impact;
import com.alfgoto.rune.gameplay.runes.Activation;
import com.alfgoto.rune.gameplay.runes.Activations;
import com.alfgoto.rune.gameplay.zap.ZapTargets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.util.Vector;

/**
 * Ground Slam (docs/jobs/agility.md): sneaking high enough in the air starts a slam. {@link #tick} (every tick)
 * pushes the player straight down until they stand on something, then the {@link Impact} happens. A slam gives no
 * fall damage. It ends with no impact in water or lava, on a ladder, with wings, flying, after a teleport, or when
 * the player stops going down.
 */
final class GroundSlamListener implements Listener {

    static final String ID = "ground_slam";
    /** Look presets: the start of the slam and the fall. The impact look is {@link #ID}. */
    static final String START_ID = "ground_slam_start";

    static final String FALL_ID = "ground_slam_fall";

    /** Ticks without going down before a slam is given up (a slime bounce, Levitation). Room for a high ping. */
    static final int STALL_TICKS = 20;

    /** Half the width of a player: the columns under the feet that may hold them. */
    private static final double HALF_WIDTH = 0.3;

    private static final class Slam {
        final Location start;
        double lowestY;
        int stalled;
        int ticks;

        Slam(Location start) {
            this.start = start;
            this.lowestY = start.getY();
        }
    }

    private final ToDoubleFunction<Player> damagePerBlock;
    private final GroundSlamRules rules;
    private final double speed;
    private final Predicate<Player> onWall;
    private final Activations activations;
    private final Map<UUID, Slam> slams = new HashMap<>();

    /**
     * @param damagePerBlock the stacked Ground Slam value of a player (0 without the Rune)
     * @param speed the fall speed of a slam, in blocks per tick
     * @param onWall whether a player holds a wall (Wall Climb): sneak stays there, as on a ladder
     */
    GroundSlamListener(
            ToDoubleFunction<Player> damagePerBlock,
            GroundSlamRules rules,
            double speed,
            Predicate<Player> onWall,
            Activations activations) {
        this.activations = activations;
        this.damagePerBlock = damagePerBlock;
        this.rules = rules;
        this.speed = speed;
        this.onWall = onWall;
    }

    boolean slamming(Player player) {
        return slams.containsKey(player.getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSneak(PlayerToggleSneakEvent event) {
        Player player = event.getPlayer();
        if (!event.isSneaking() || slamming(player) || !canSlam(player) || player.isOnGround()
                || damagePerBlock.applyAsDouble(player) <= 0 || !highEnough(player.getLocation())) {
            return;
        }
        slams.put(player.getUniqueId(), new Slam(player.getLocation()));
        push(player);
        EffectUsedEvent.fire(player, START_ID, player.getLocation(), List.of(), 0);
    }

    /** One tick of a running slam: keeps the player going down, or ends it. */
    void tick(Player player) {
        Slam slam = slams.get(player.getUniqueId());
        if (slam == null) {
            return;
        }
        Location at = player.getLocation();
        if (player.isDead() || at.getWorld() != slam.start.getWorld()) {
            slams.remove(player.getUniqueId());
            return;
        }
        if (player.isOnGround()) {
            slams.remove(player.getUniqueId());
            player.setFallDistance(0);
            land(player, slam.start, at);
            return;
        }
        if (at.getY() < slam.lowestY - 0.01) {
            slam.lowestY = at.getY();
            slam.stalled = 0;
        } else {
            slam.stalled++;
        }
        if (slam.stalled > STALL_TICKS || !canSlam(player)) {
            slams.remove(player.getUniqueId());
            return;
        }
        push(player);
        if (slam.ticks++ % 2 == 0) {
            EffectUsedEvent.fire(player, FALL_ID, at, List.of(), 0);
        }
    }

    private void land(Player player, Location start, Location at) {
        // The Rune is read at landing: boots taken off on the way down do nothing.
        double perBlock = damagePerBlock.applyAsDouble(player);
        if (perBlock <= 0) {
            return;
        }
        double radius = rules.radius(perBlock);
        double damage = GroundSlamRules.damage(perBlock, start.getY(), at.getY());
        // No cooldown. The echo is a second impact where the player stands then, as strong as the first.
        Activation use = Activation.of(
                        ID,
                        Component.translatable("rune.item.ground_slam", "Ground Slam"),
                        0,
                        () -> strike(player, start, at, radius, damage))
                .withAgain(() -> strike(player, start, player.getLocation(), radius, damage));
        activations.use(player, new Activations.Input(Activations.Input.Kind.LANDING, null), List.of(use));
    }

    private static boolean strike(Player player, Location start, Location at, double radius, double damage) {
        Impact.strike(player, ID, start, at, radius, damage, ZapTargets::isTarget);
        return true;
    }

    private void push(Player player) {
        player.setVelocity(new Vector(0, -speed, 0));
        player.setFallDistance(0);
    }

    /** Not while gliding, flying, riding (sneaking dismounts), climbing or in water or lava. */
    private boolean canSlam(Player player) {
        return player.getGameMode() != GameMode.SPECTATOR
                && !player.isGliding()
                && !player.isFlying()
                && !player.isInsideVehicle()
                && !player.isClimbing()
                && !onWall.test(player)
                && !player.isInWater()
                && !player.isInLava();
    }

    private boolean highEnough(Location feet) {
        World world = feet.getWorld();
        for (double x : new double[] {-HALF_WIDTH, HALF_WIDTH}) {
            for (double z : new double[] {-HALF_WIDTH, HALF_WIDTH}) {
                int blockX = (int) Math.floor(feet.getX() + x);
                int blockZ = (int) Math.floor(feet.getZ() + z);
                if (!rules.highEnough(feet.getY(), y -> isGround(world.getBlockAt(blockX, y, blockZ)))) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean isGround(Block block) {
        return block.getType().isSolid() || block.isLiquid();
    }

    /** The fall damage of the landing is dealt before the next {@link #tick}, while the slam still runs. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onFall(EntityDamageEvent event) {
        if (event.getCause() == EntityDamageEvent.DamageCause.FALL
                && event.getEntity() instanceof Player player && slamming(player)) {
            event.setCancelled(true);
        }
    }

    /** An ender pearl or a portal mid-slam must not count as blocks fallen. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        slams.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        slams.remove(event.getEntity().getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        slams.remove(event.getPlayer().getUniqueId());
    }
}
