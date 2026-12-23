package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.destroystokyo.paper.event.player.PlayerJumpEvent;
import java.util.List;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier.Operation;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/**
 * The Moon Jump Rune (docs/jobs/agility.md): lower gravity, as one {@link AttributeLayers} layer. Sneaking in the air
 * and gliding give normal gravity back, and a rider gets none (their mount does: {@link MountRunes}). Run a few times
 * a second from a Heartbeat. A Rune value is a percent of gravity taken away. Fall damage is left to vanilla.
 */
final class MoonJump implements Listener {

    static final String ID = "moon_jump";

    private final ActiveEffects effects;
    private final AttributeLayers layers;

    MoonJump(ActiveEffects effects, AttributeLayers layers) {
        this.effects = effects;
        this.layers = layers;
    }

    /** Sets (or clears) the gravity layer of {@code player} from what they wear and do now. */
    void apply(Player player) {
        double percent = lowering(player);
        layers.set(player, Attribute.GRAVITY, ID, -percent / 100, Operation.MULTIPLY_SCALAR_1);
    }

    /** Removes the layer (shutdown). */
    void clear(Player player) {
        layers.clear(player, Attribute.GRAVITY, ID);
    }

    /** A jump with low gravity: its own puff and chime. A sneak jump is a normal jump, so it gets none. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onJump(PlayerJumpEvent event) {
        Player player = event.getPlayer();
        if (player.isSneaking() || lowering(player) <= 0) {
            return;
        }
        EffectUsedEvent.fire(player, ID, event.getFrom(), List.of(), 0);
    }

    /** The percent of gravity taken away from {@code player} right now (0 = normal gravity). */
    @SuppressWarnings("deprecation") // isOnGround is told by the client, which also computes the fall.
    private double lowering(Player player) {
        boolean sneakingInTheAir = player.isSneaking() && !player.isOnGround();
        if (sneakingInTheAir || player.isGliding() || player.isInsideVehicle()) {
            return 0;
        }
        return Math.max(0, effects.total(player, ID));
    }
}
