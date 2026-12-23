package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;

/**
 * What Auto-step does (docs/jobs/agility.md): while not sneaking, the step height of the player is at least the
 * Rune value, in blocks. It never adds up with another source: the highest step counts
 * ({@link AttributeLayers#raiseTo}). A rider gets none (their mount does: {@link MountRunes}). Run a few times a second
 * from a Heartbeat.
 *
 * <p>A step higher than a vanilla one gets the {@code auto_step} particles and sound: the player was on the ground
 * on two beats in a row, and higher on the second one.
 */
final class AutoStep {

    static final String ID = "auto_step";

    /** The vanilla step of a player: a rise up to this is not ours. */
    private static final double VANILLA_STEP = 0.6;
    /** More sideways movement than this between two beats is a teleport, not a step. */
    private static final double MAX_MOVE = 1.5;

    private final ActiveEffects effects;
    private final AttributeLayers layers;
    /** Where each player with the Rune stood on the ground at the last beat (gone while in the air). */
    private final Map<UUID, Location> ground = new HashMap<>();

    AutoStep(ActiveEffects effects, AttributeLayers layers) {
        this.effects = effects;
        this.layers = layers;
    }

    /** One beat: sets the step height, then shows the step if the player just took one. */
    void beat(Player player, boolean onGround) {
        double height = apply(player, player.isSneaking());
        UUID id = player.getUniqueId();
        if (height <= 0 || !onGround) {
            ground.remove(id);
            return;
        }
        Location now = player.getLocation();
        Location before = ground.put(id, now);
        if (before != null && isStep(before, now, stepHeight(player))) {
            EffectUsedEvent.fire(player, ID, now, List.of(), 0);
        }
    }

    /** Sets the layer of {@code player} and returns the Rune's step height (0 = off). */
    double apply(Player player, boolean sneaking) {
        double height = sneaking || player.isInsideVehicle() ? 0 : highest(effects.sources(player));
        if (height > 0) {
            layers.raiseTo(player, Attribute.STEP_HEIGHT, ID, height);
        } else {
            layers.clear(player, Attribute.STEP_HEIGHT, ID);
        }
        return height;
    }

    /** Removes the layer (quit, shutdown). */
    void clear(Player player) {
        ground.remove(player.getUniqueId());
        layers.clear(player, Attribute.STEP_HEIGHT, ID);
    }

    /** Whether going from {@code before} to {@code now}, both on the ground, was a step only this Rune allows. */
    static boolean isStep(Location before, Location now, double stepHeight) {
        if (!before.getWorld().equals(now.getWorld())) {
            return false;
        }
        double rise = now.getY() - before.getY();
        double x = now.getX() - before.getX();
        double z = now.getZ() - before.getZ();
        return rise > VANILLA_STEP && rise <= stepHeight + 0.01 && x * x + z * z <= MAX_MOVE * MAX_MOVE;
    }

    /** Several sources don't add up: the highest one. */
    static double highest(List<Stacking.Source> sources) {
        return sources.stream()
                .filter(source -> source.effectId().equals(ID))
                .mapToDouble(Stacking.Source::value)
                .max()
                .orElse(0);
    }

    private static double stepHeight(Player player) {
        AttributeInstance instance = player.getAttribute(Attribute.STEP_HEIGHT);
        return instance == null ? 0 : instance.getValue();
    }
}
