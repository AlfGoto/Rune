package com.alfgoto.rune.gameplay.runes;

import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.plugin.Plugin;

/**
 * Applies the speed bonus when the player starts mining a block. The bonus is a temporary modifier on the
 * player's block break speed. It is replaced at the start of every block, so it always matches the tool in
 * hand and the block being mined.
 */
final class SpeedListener implements Listener {

    /** The lowest speed change: -95%. */
    private static final double MIN_FACTOR = -0.95;

    private static final String LAYER = "mining_speed";

    private final SpeedBonuses bonuses;
    private final AttributeLayers layers;

    SpeedListener(Plugin plugin, SpeedBonuses bonuses) {
        this.bonuses = bonuses;
        this.layers = new AttributeLayers(plugin);
    }

    @EventHandler
    public void onStartMining(BlockDamageEvent event) {
        Player player = event.getPlayer();
        double percent = bonuses.percent(event.getItemInHand(), player, event.getBlock());
        // A Trait drawback can slow mining down, but never to a full stop.
        double factor = percent == 0 ? 0 : Math.max(percent / 100, MIN_FACTOR);
        layers.set(player, Attribute.BLOCK_BREAK_SPEED, LAYER, factor, AttributeModifier.Operation.MULTIPLY_SCALAR_1);
    }
}
