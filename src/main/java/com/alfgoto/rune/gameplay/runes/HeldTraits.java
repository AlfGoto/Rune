package com.alfgoto.rune.gameplay.runes;

import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.gameplay.effects.Stacking;
import java.util.List;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * Effects that work while a Rune Tool is held in the main hand (Trait bindings or installed Runes), checked
 * every couple of ticks:
 * <ul>
 *   <li>{@value #NO_WATER_PENALTY}: cancels the vanilla underwater mining penalty.</li>
 *   <li>{@value #WATER_STRIDE}: water does not slow swimming (water movement efficiency pushed to 1).</li>
 * </ul>
 */
public final class HeldTraits implements Runnable {

    public static final String NO_WATER_PENALTY = "no_water_penalty";
    public static final String WATER_STRIDE = "water_stride";

    /** Vanilla underwater mining speed attribute is 0.2; +0.8 brings it back to 1. */
    private static final double WATER_PENALTY_FIX = 0.8;

    private final ActiveEffects effects;
    private static final String WATER_LAYER = "held_no_water_penalty";
    private static final String STRIDE_LAYER = "held_water_stride";

    private final Plugin plugin;
    private final AttributeLayers layers;

    public HeldTraits(Plugin plugin, ActiveEffects effects) {
        this.plugin = plugin;
        this.effects = effects;
        this.layers = new AttributeLayers(plugin);
    }

    @Override
    public void run() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            penalties(player, effects.tool(player));
        }
    }

    /** Removes everything this class put on players and in their view (on shutdown). */
    public void clear() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            layers.clear(player, Attribute.SUBMERGED_MINING_SPEED, WATER_LAYER);
            layers.clear(player, Attribute.WATER_MOVEMENT_EFFICIENCY, STRIDE_LAYER);
        }
    }

    private void penalties(Player player, List<Stacking.Source> sources) {
        boolean noWater = Stacking.total(NO_WATER_PENALTY, sources) > 0;
        boolean stride = Stacking.total(WATER_STRIDE, sources) > 0;
        layers.set(player, Attribute.WATER_MOVEMENT_EFFICIENCY, STRIDE_LAYER, stride ? 1 : 0,
                AttributeModifier.Operation.ADD_NUMBER);
        layers.set(player, Attribute.SUBMERGED_MINING_SPEED, WATER_LAYER, noWater ? WATER_PENALTY_FIX : 0,
                AttributeModifier.Operation.ADD_NUMBER);
    }
}
