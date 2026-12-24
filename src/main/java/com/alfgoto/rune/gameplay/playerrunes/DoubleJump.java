package com.alfgoto.rune.gameplay.playerrunes;

import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import org.bukkit.GameMode;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.player.PlayerInputEvent;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;

/**
 * Double Jump (docs/player-runes.md): extra jumps in the air, as many as the stacked value of the effect (the
 * Rune on the player plus the same Rune in armor).
 *
 * <p>Every new press of the jump key in the air ({@link PlayerInputEvent}) is one jump. Landing gives the jumps
 * back, only with a solid block under the feet: "on ground" comes from the client, so it is not enough alone.
 * Flight is never turned on ({@code allowFlight} needs a double tap for each jump, and cancels fall damage).
 * Only Survival and Adventure players who cannot fly are touched.
 */
public final class DoubleJump implements Listener {

    /** Ticks after a jump during which landing does not give the jumps back (the client still says "on ground"). */
    private static final int LAND_DELAY_TICKS = 6;
    /** How far under the feet the server looks for the block the player landed on. */
    private static final double GROUND_DEPTH = 0.1;
    /** Ticks after the last jump during which the flying kick is cancelled. */
    private static final int KICK_GRACE_TICKS = 20;

    private final ActiveEffects effects;
    private final double upward;
    private final double horizontalBoost;
    private final Predicate<Player> onWall;
    private final Map<UUID, State> states = new HashMap<>();
    /** Players whose jump key is down: a held key is one press. */
    private final Set<UUID> holding = new HashSet<>();

    private static final class State {
        int used;
        int lastJumpTick;
    }

    /**
     * @param upward the vertical speed of a jump (a normal jump is about 0.42)
     * @param horizontalBoost a share of the current horizontal speed added on a jump (0.15 = 15% more)
     * @param onWall whether a player holds a wall (Wall Climb): the jump key climbs, as on a ladder
     */
    public DoubleJump(ActiveEffects effects, double upward, double horizontalBoost, Predicate<Player> onWall) {
        this.onWall = onWall;
        this.effects = effects;
        this.upward = upward;
        this.horizontalBoost = horizontalBoost;
    }

    /** Gives the jumps back to a player who is standing on the ground. */
    public void tick(Player player, boolean onGround) {
        State state = states.get(player.getUniqueId());
        if (state != null && onGround && player.getTicksLived() - state.lastJumpTick >= LAND_DELAY_TICKS
                && standsOnSolid(player)) {
            states.remove(player.getUniqueId());
        }
    }

    @EventHandler
    public void onInput(PlayerInputEvent event) {
        Player player = event.getPlayer();
        if (!event.getInput().isJump()) {
            holding.remove(player.getUniqueId());
        } else if (holding.add(player.getUniqueId())) {
            press(player);
        }
    }

    private void press(Player player) {
        boolean onGround = player.isOnGround();
        tick(player, onGround);
        // On the ground, in water or on a ladder, the jump key does its vanilla job.
        if (onGround || !mayJump(player) || player.isInsideVehicle() || player.isGliding()
                || player.isInWater() || player.isClimbing() || onWall.test(player)) {
            return;
        }
        State state = states.get(player.getUniqueId());
        if ((state == null ? 0 : state.used) >= jumps(player)) {
            return;
        }
        if (state == null) {
            state = new State();
            states.put(player.getUniqueId(), state);
        }
        state.used++;
        state.lastJumpTick = player.getTicksLived();
        Vector velocity = player.getVelocity();
        player.setVelocity(new Vector(
                velocity.getX() * (1 + horizontalBoost), upward, velocity.getZ() * (1 + horizontalBoost)));
        player.setFallDistance(0);
        player.getWorld().spawnParticle(Particle.GUST, player.getLocation(), 1);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_WIND_CHARGE_WIND_BURST, 0.7f, 1.2f);
    }

    /** Wings only open once no jump is left (docs/jobs/agility.md, "Space in the air, in this order"). */
    @EventHandler(ignoreCancelled = true)
    public void onGlide(EntityToggleGlideEvent event) {
        if (!event.isGliding() || !(event.getEntity() instanceof Player player) || !mayJump(player)) {
            return;
        }
        State state = states.get(player.getUniqueId());
        int used = state == null ? 0 : state.used;
        // The press that used the last jump must not open the wings too.
        boolean justJumped = state != null && player.getTicksLived() - state.lastJumpTick <= 1;
        if (used < jumps(player) || justJumped) {
            event.setCancelled(true);
        }
    }

    /**
     * Many jumps in a row can look like flying to the server: no kick for that. Only right after a jump, so a
     * player cannot float forever after one.
     */
    @EventHandler(ignoreCancelled = true)
    public void onKick(PlayerKickEvent event) {
        Player player = event.getPlayer();
        State state = states.get(player.getUniqueId());
        if (event.getCause() == PlayerKickEvent.Cause.FLYING_PLAYER && state != null
                && player.getTicksLived() - state.lastJumpTick <= KICK_GRACE_TICKS) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        states.remove(event.getPlayer().getUniqueId());
        holding.remove(event.getPlayer().getUniqueId());
    }

    /**
     * The server's own blocks under the feet, over the whole width of the player (Growth and Shrink included). The
     * one "has really landed" check, also used by Take-off.
     */
    public static boolean standsOnSolid(Player player) {
        BoundingBox body = player.getBoundingBox();
        return player.getWorld().hasCollisionsIn(new BoundingBox(body.getMinX(), body.getMinY() - GROUND_DEPTH,
                body.getMinZ(), body.getMaxX(), body.getMinY(), body.getMaxZ()));
    }

    private int jumps(Player player) {
        return (int) Math.floor(effects.total(player, PlayerRuneIds.DOUBLE_JUMP));
    }

    /** Creative, Spectator and players who can already fly (the Flying Sword Rune) are left alone. */
    private static boolean mayJump(Player player) {
        return (player.getGameMode() == GameMode.SURVIVAL || player.getGameMode() == GameMode.ADVENTURE)
                && !player.getAllowFlight()
                && !player.isFlying();
    }
}
