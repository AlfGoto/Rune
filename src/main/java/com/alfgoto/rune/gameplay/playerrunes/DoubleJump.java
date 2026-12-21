package com.alfgoto.rune.gameplay.playerrunes;

import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.GameMode;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

/**
 * Double Jump (docs/player-runes.md): extra jumps in the air, as many as the stacked value of the effect (the
 * Rune on the player plus the same Rune in armor).
 *
 * <p>Paper has no jump-in-air event, so a player with jumps left gets {@code allowFlight}; pressing jump in the
 * air then fires {@link PlayerToggleFlightEvent}, which is cancelled and turned into a push. Landing gives the
 * jumps back. Only Survival and Adventure players are touched, and only when this class turned flight on: a
 * player who can fly for another reason (Creative, another plugin) is left as they are, and so is a player who
 * is flying right now (the Flying Sword Rune uses {@code allowFlight} too).
 */
public final class DoubleJump implements Listener {

    /** Ticks after a jump during which landing does not give the jumps back (the client still says "on ground"). */
    private static final int LAND_DELAY_TICKS = 6;

    private final Plugin plugin;
    private final ActiveEffects effects;
    private final double upward;
    private final double horizontalBoost;
    private final Map<UUID, State> states = new HashMap<>();

    private static final class State {
        int used;
        boolean granted;
        int lastJumpTick = Integer.MIN_VALUE / 2;
    }

    /**
     * @param upward the vertical speed of a jump (a normal jump is about 0.42)
     * @param horizontalBoost a share of the current horizontal speed added on a jump (0.15 = 15% more)
     */
    public DoubleJump(Plugin plugin, ActiveEffects effects, double upward, double horizontalBoost) {
        this.plugin = plugin;
        this.effects = effects;
        this.upward = upward;
        this.horizontalBoost = horizontalBoost;
    }

    /** Updates flight and the jumps left of {@code player}, who is (or is not) standing on the ground. */
    public void tick(Player player, boolean onGround) {
        UUID id = player.getUniqueId();
        if (player.isFlying()) {
            return; // someone is flying (the Flying Sword Rune): never take that flight away
        }
        if (!survival(player)) {
            states.remove(id); // Creative and Spectator flight is not ours to touch
            return;
        }
        int jumps = (int) Math.floor(effects.total(player, PlayerRuneIds.DOUBLE_JUMP));
        State state = states.get(id);
        if (state == null) {
            if (jumps <= 0 || player.getAllowFlight()) {
                return; // nothing to do, or the player can already fly for another reason
            }
            state = new State();
            states.put(id, state);
        }
        if (onGround && player.getTicksLived() - state.lastJumpTick >= LAND_DELAY_TICKS) {
            state.used = 0;
        }
        boolean wantFlight = state.used < jumps;
        if (wantFlight && !player.getAllowFlight()) {
            player.setAllowFlight(true);
            state.granted = true;
        } else if (!wantFlight && state.granted) {
            player.setAllowFlight(false);
            state.granted = false;
            if (jumps <= 0) {
                states.remove(id);
            }
        }
    }

    @EventHandler
    public void onToggleFlight(PlayerToggleFlightEvent event) {
        Player player = event.getPlayer();
        State state = states.get(player.getUniqueId());
        if (state == null || !state.granted || !event.isFlying() || !survival(player)) {
            return;
        }
        event.setCancelled(true);
        if (player.isOnGround()) {
            return; // a jump on the ground is a normal jump
        }
        int jumps = (int) Math.floor(effects.total(player, PlayerRuneIds.DOUBLE_JUMP));
        if (state.used >= jumps) {
            player.setAllowFlight(false);
            state.granted = false;
            return;
        }
        state.used++;
        state.lastJumpTick = player.getTicksLived();
        Vector velocity = player.getVelocity();
        player.setVelocity(new Vector(
                velocity.getX() * (1 + horizontalBoost), upward, velocity.getZ() * (1 + horizontalBoost)));
        player.setFallDistance(0);
        player.getWorld().spawnParticle(Particle.GUST, player.getLocation(), 1);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_WIND_CHARGE_WIND_BURST, 0.7f, 1.2f);
        if (state.used >= jumps) {
            player.setAllowFlight(false);
            state.granted = false;
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        State state = states.remove(player.getUniqueId());
        if (state != null && state.granted && survival(player)) {
            player.setAllowFlight(false);
        }
    }

    /** Takes back the flight this class gave (on shutdown). */
    public void clear() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            State state = states.get(player.getUniqueId());
            if (state != null && state.granted && survival(player)) {
                player.setAllowFlight(false);
            }
        }
        states.clear();
    }

    private static boolean survival(Player player) {
        return player.getGameMode() == GameMode.SURVIVAL || player.getGameMode() == GameMode.ADVENTURE;
    }
}
