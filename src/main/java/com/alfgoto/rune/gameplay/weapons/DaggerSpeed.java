package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.foundations.config.ToolConfig;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolStats;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * A dagger in the main hand gives {@code tools.dagger-move-speed} % move speed (docs/jobs/combat-archery.md,
 * "Base stats"). It is one {@link AttributeLayers} layer, set while the dagger is held and cleared when it is put away.
 */
public final class DaggerSpeed {

    static final String LAYER = "dagger_speed";

    private final Plugin plugin;
    private final ItemRegistry items;
    private final ToolConfig config;
    private final AttributeLayers layers;

    public DaggerSpeed(Plugin plugin, ItemRegistry items, ToolConfig config) {
        this.plugin = plugin;
        this.items = items;
        this.config = config;
        this.layers = new AttributeLayers(plugin);
    }

    /** Sets or clears the move speed layer of {@code player} (called by the Heartbeat). */
    public void tick(Player player) {
        boolean dagger = items.of(player.getInventory().getItemInMainHand())
                .flatMap(items::toolStats)
                .map(ToolStats::kind)
                .filter(kind -> kind == ToolKind.DAGGER)
                .isPresent();
        layers.set(
                player,
                Attribute.MOVEMENT_SPEED,
                LAYER,
                dagger ? config.daggerMoveSpeedPercent() / 100 : 0,
                AttributeModifier.Operation.MULTIPLY_SCALAR_1);
    }

    /** Removes the layer from every online player (on shutdown). */
    public void clear() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            layers.clear(player, Attribute.MOVEMENT_SPEED, LAYER);
        }
    }
}
