package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.input.JumpPressEvent;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.runes.Activation;
import com.alfgoto.rune.gameplay.runes.Activations;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.ToDoubleFunction;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

/**
 * The Charged Jump Rune (docs/jobs/agility.md): sneaking on the ground charges, Space launches. {@link #tick} (every
 * tick) counts the charge and gives the pushes of a launch: from the scheduler, so the server's own jump cannot
 * overwrite them. Releasing sneak drops the charge, and nothing charges in the air. Fall damage is left to vanilla.
 */
final class ChargedJumpListener implements Listener {

    static final String ID = "charged_jump";
    /** Look preset of the charge: its radius is the ring around the feet, and sets the pitch. */
    static final String CHARGE_ID = "charged_jump_charge";

    /** Ticks between two charging sounds. */
    private static final int CHARGE_LOOK_TICKS = 4;
    /** The ring grows from the first to the second radius over {@link #RING_TICKS}, then stays. */
    private static final double RING_START = 0.5;

    private static final double RING_END = 1.5;
    private static final int RING_TICKS = 200;
    /** Ticks without going up before a launch is over (landing, ceiling). Room for a high ping. */
    static final int STALL_TICKS = 20;

    private static final class Climb {
        int fullPushes;
        final double lastPush;
        boolean pushing = true;
        double highestY;
        int stalled;

        Climb(ChargedJumpRules.Launch launch, double y) {
            this.fullPushes = launch.fullPushes();
            this.lastPush = launch.lastPush();
            this.highestY = y;
        }
    }

    private final ToDoubleFunction<Player> blocksPerStep;
    private final ChargedJumpRules rules;
    private final Activations activations;
    private final Map<UUID, Integer> charges = new HashMap<>();
    private final Map<UUID, Climb> climbs = new HashMap<>();

    /** @param blocksPerStep the stacked Charged Jump value of a player (0 without the Rune) */
    ChargedJumpListener(ToDoubleFunction<Player> blocksPerStep, ChargedJumpRules rules, Activations activations) {
        this.activations = activations;
        this.blocksPerStep = blocksPerStep;
        this.rules = rules;
    }

    void tick(Player player) {
        climb(player);
        charge(player);
    }

    private void charge(Player player) {
        UUID id = player.getUniqueId();
        if (!player.isSneaking() || !canCharge(player) || blocksPerStep.applyAsDouble(player) <= 0) {
            charges.remove(id);
            return;
        }
        int ticks = charges.merge(id, 1, Integer::sum);
        if (ticks >= rules.stepTicks() && (ticks - rules.stepTicks()) % CHARGE_LOOK_TICKS == 0) {
            double ring = RING_START + (RING_END - RING_START) * Math.min(1, (double) ticks / RING_TICKS);
            EffectUsedEvent.fire(player, CHARGE_ID, player.getLocation(), List.of(), ring);
        }
    }

    @EventHandler
    public void onJumpPress(JumpPressEvent event) {
        // No sneak time: sneak was released in the same input as the jump.
        if (event.where() != JumpPressEvent.Where.GROUND || event.sneakSeconds() <= 0) {
            return;
        }
        Player player = event.player();
        Integer ticks = charges.remove(player.getUniqueId());
        if (ticks == null || !canCharge(player)) {
            return;
        }
        // Read at the jump: leggings taken off during the charge do nothing.
        double bonus = rules.bonus(ticks, blocksPerStep.applyAsDouble(player));
        if (bonus <= 0) {
            return;
        }
        double height = ChargedJumpRules.apex(jumpSpeed(player)) + bonus;
        // No cooldown. The echo is the same launch, once the climb is over, if the player is still free to climb.
        Activation use = Activation.of(
                        ID,
                        Component.translatable("rune.item.charged_jump", "Charged Jump"),
                        0,
                        () -> launch(player, height, bonus))
                .withAgain(() -> canClimb(player) && launch(player, height, bonus))
                .withStillRunning(() -> climbs.containsKey(player.getUniqueId()));
        activations.use(player, new Activations.Input(Activations.Input.Kind.SPACE, null), List.of(use));
    }

    /** The launch itself: the first use and its echo. */
    private boolean launch(Player player, double height, double bonus) {
        climbs.put(player.getUniqueId(), new Climb(ChargedJumpRules.launch(height), player.getLocation().getY()));
        EffectUsedEvent.fire(player, ID, player.getLocation(), List.of(), bonus);
        return true;
    }

    private void climb(Player player) {
        Climb climb = climbs.get(player.getUniqueId());
        if (climb == null) {
            return;
        }
        double y = player.getLocation().getY();
        if (y > climb.highestY + 0.01) {
            climb.highestY = y;
            climb.stalled = 0;
        } else {
            climb.stalled++;
        }
        if (climb.stalled > STALL_TICKS || !canClimb(player)) {
            climbs.remove(player.getUniqueId());
            return;
        }
        if (!climb.pushing) {
            return;
        }
        if (climb.fullPushes > 0) {
            climb.fullPushes--;
            push(player, ChargedJumpRules.MAX_PUSH);
        } else {
            climb.pushing = false;
            push(player, climb.lastPush);
        }
    }

    private static void push(Player player, double speed) {
        player.setVelocity(new Vector(0, speed, 0));
    }

    private static double jumpSpeed(Player player) {
        PotionEffect boost = player.getPotionEffect(PotionEffectType.JUMP_BOOST);
        int levels = boost == null ? 0 : boost.getAmplifier() + 1;
        return ChargedJumpRules.JUMP_SPEED + ChargedJumpRules.JUMP_BOOST_SPEED * levels;
    }

    /** On the ground and on foot: not riding (sneaking dismounts), not on a ladder, not in water or lava. */
    @SuppressWarnings("deprecation") // isOnGround is told by the client, which also does the jump.
    private static boolean canCharge(Player player) {
        return player.isOnGround() && canClimb(player);
    }

    private static boolean canClimb(Player player) {
        return player.getGameMode() != GameMode.SPECTATOR
                && !player.isDead()
                && !player.isGliding()
                && !player.isFlying()
                && !player.isInsideVehicle()
                && !player.isClimbing()
                && !player.isInWater()
                && !player.isInLava();
    }

    /** Releasing sneak drops the charge. Sneaking again in the air (a Ground Slam) ends the pushes. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSneak(PlayerToggleSneakEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        if (event.isSneaking()) {
            climbs.remove(id);
        } else {
            charges.remove(id);
        }
    }

    /** A long climb looks like flying to the server: no kick for that. */
    @EventHandler(ignoreCancelled = true)
    public void onKick(PlayerKickEvent event) {
        if (event.getCause() == PlayerKickEvent.Cause.FLYING_PLAYER
                && climbs.containsKey(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        forget(event.getPlayer());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        forget(event.getEntity());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        forget(event.getPlayer());
    }

    private void forget(Player player) {
        charges.remove(player.getUniqueId());
        climbs.remove(player.getUniqueId());
    }
}
