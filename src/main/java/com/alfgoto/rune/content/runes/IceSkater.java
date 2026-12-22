package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier.Operation;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;

/**
 * Ice Skater (docs/jobs/agility.md): while sprinting, the player slides like on ice and builds speed. Two
 * {@link AttributeLayers} layers, so it composes with Swiftness and the Gale pieces: the ground gets slippery at
 * once ({@code FRICTION_MODIFIER}), the speed grows up to the Rank value ({@code MOVEMENT_SPEED}). Run from a
 * Heartbeat; sneaking clears it without waiting for the next beat.
 */
final class IceSkater implements Listener {

    static final String ID = "ice_skater";

    /** The effect id of the snow left behind (its own preset). */
    static final String TRAIL = "ice_skater_trail";

    private static final int TRAIL_TICKS = 4;

    private final ActiveEffects effects;
    private final AttributeLayers layers;
    private final int rampTicks;
    private final double frictionModifier;

    /** Ticks each sliding player has been sliding for. */
    private final Map<UUID, Integer> sliding = new HashMap<>();

    IceSkater(ActiveEffects effects, AttributeLayers layers, int rampTicks, double frictionModifier) {
        this.effects = effects;
        this.layers = layers;
        this.rampTicks = Math.max(1, rampTicks);
        this.frictionModifier = frictionModifier;
    }

    /** One beat, {@code ticks} after the last one. */
    void tick(Player player, int ticks) {
        double top = effects.total(player, ID) / 100;
        if (top <= 0 || !canSlide(player)) {
            stop(player);
            return;
        }
        Integer before = sliding.get(player.getUniqueId());
        int time = before == null ? 0 : before + ticks;
        sliding.put(player.getUniqueId(), time);

        layers.set(player, Attribute.FRICTION_MODIFIER, ID, frictionModifier - 1, Operation.MULTIPLY_SCALAR_1);
        double speed = top * Math.min(1, (double) time / rampTicks);
        layers.set(player, Attribute.MOVEMENT_SPEED, ID, speed, Operation.MULTIPLY_SCALAR_1);

        if (before == null) {
            EffectUsedEvent.fire(player, ID, player.getLocation(), List.of(), 0);
        } else if (time % TRAIL_TICKS == 0 && player.isOnGround()) {
            EffectUsedEvent.fire(player, TRAIL, player.getLocation(), List.of(), 0);
        }
    }

    /** Ends the slide of {@code player}: normal ground and speed, and the next slide starts from zero. */
    void stop(Player player) {
        if (sliding.remove(player.getUniqueId()) == null) {
            return;
        }
        layers.clear(player, Attribute.FRICTION_MODIFIER, ID);
        layers.clear(player, Attribute.MOVEMENT_SPEED, ID);
    }

    private static boolean canSlide(Player player) {
        return player.isSprinting()
                && !player.isSneaking()
                && !player.isSwimming()
                && !player.isGliding()
                && !player.isFlying()
                // On a mount the Rune is for the mount, not the rider (its own ticket).
                && !player.isInsideVehicle();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSneak(PlayerToggleSneakEvent event) {
        if (event.isSneaking()) {
            stop(event.getPlayer());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        stop(event.getPlayer());
    }
}
