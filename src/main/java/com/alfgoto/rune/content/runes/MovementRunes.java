package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier.Operation;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

/**
 * Soul Speed, Depth Strider and Swift Sneak (D18): plain Rune code, no enchantment on any item (D46). Each Rune is
 * one {@link AttributeLayers} layer, so it composes with every other layer and goes away when the Rune does.
 * Run a few times a second from a Heartbeat. A Rune value is a percent; the attribute gets value / 100.
 */
final class MovementRunes {

    static final String SOUL_SPEED = "soul_speed";
    static final String DEPTH_STRIDER = "depth_strider";
    static final String SWIFT_SNEAK = "swift_sneak";

    private final ActiveEffects effects;
    private final AttributeLayers layers;

    MovementRunes(ActiveEffects effects, AttributeLayers layers) {
        this.effects = effects;
        this.layers = layers;
    }

    /** Sets the three layers of {@code player} from the Runes they wear now. */
    void apply(Player player) {
        // Like vanilla Soul Speed, it only counts while standing on a soul block.
        double soul = onSoulBlock(player) ? percent(player, SOUL_SPEED) : 0;
        layers.set(player, Attribute.MOVEMENT_EFFICIENCY, SOUL_SPEED, soul, Operation.ADD_NUMBER);
        layers.set(
                player,
                Attribute.WATER_MOVEMENT_EFFICIENCY,
                DEPTH_STRIDER,
                percent(player, DEPTH_STRIDER),
                Operation.ADD_NUMBER);
        layers.set(player, Attribute.SNEAKING_SPEED, SWIFT_SNEAK, percent(player, SWIFT_SNEAK), Operation.ADD_NUMBER);
    }

    /** Removes the three layers (shutdown). */
    void clear(Player player) {
        layers.clear(player, Attribute.MOVEMENT_EFFICIENCY, SOUL_SPEED);
        layers.clear(player, Attribute.WATER_MOVEMENT_EFFICIENCY, DEPTH_STRIDER);
        layers.clear(player, Attribute.SNEAKING_SPEED, SWIFT_SNEAK);
    }

    private double percent(Player player, String id) {
        return Math.max(0, effects.total(player, id)) / 100;
    }

    /** Whether {@code mover} (a player or a mount) stands on a soul block. */
    static boolean onSoulBlock(Entity mover) {
        // Like vanilla: the block just under the feet.
        return isSoulBlock(mover.getLocation().subtract(0, 0.5, 0).getBlock().getType());
    }

    static boolean isSoulBlock(Material type) {
        return type == Material.SOUL_SAND || type == Material.SOUL_SOIL;
    }
}
