package com.alfgoto.rune.gameplay.runes;

import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.player.PlayerQuitEvent;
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

    private final Map<UUID, Block> mining = new HashMap<>();

    SpeedListener(Plugin plugin, SpeedBonuses bonuses) {
        this.bonuses = bonuses;
        this.layers = new AttributeLayers(plugin);
    }

    @EventHandler
    public void onStartMining(BlockDamageEvent event) {
        mining.put(event.getPlayer().getUniqueId(), event.getBlock());
        apply(event.getPlayer(), event.getBlock());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        mining.remove(event.getPlayer().getUniqueId());
    }

    /** Applies the bonus again for the last block the player mined: a live bonus can change in the middle of it. */
    void reapply(Player player) {
        Block block = mining.get(player.getUniqueId());
        if (block != null && block.getWorld().equals(player.getWorld())) {
            apply(player, block);
        }
    }

    private void apply(Player player, Block block) {
        double percent = bonuses.percent(player, block);
        // A Trait drawback can slow mining down, but never to a full stop.
        double speed = 1 + Math.max(percent / 100, MIN_FACTOR);
        // Curses come last: they multiply the result.
        double factor = speed * bonuses.curseFactor(player) - 1;
        layers.set(player, Attribute.BLOCK_BREAK_SPEED, LAYER, factor, AttributeModifier.Operation.MULTIPLY_SCALAR_1);
    }
}
