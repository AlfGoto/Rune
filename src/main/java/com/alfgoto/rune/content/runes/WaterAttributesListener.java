package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsChangedEvent;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Respiration and Aqua Affinity (D46): two {@link AttributeLayers} layers, set while a helmet with the Rune is worn
 * and not Broken, cleared otherwise. Respiration = {@code OXYGEN_BONUS} (vanilla: +1 per level). Aqua Affinity =
 * {@code SUBMERGED_MINING_SPEED} (vanilla: +0.8, which brings the 0.2 base to normal speed).
 */
final class WaterAttributesListener implements Listener {

    private final AttributeLayers layers;
    private final ActiveEffects effects;
    private final double oxygenPerRank;
    private final double submergedBonus;

    WaterAttributesListener(
            AttributeLayers layers, ActiveEffects effects, double oxygenPerRank, double submergedBonus) {
        this.layers = layers;
        this.effects = effects;
        this.oxygenPerRank = oxygenPerRank;
        this.submergedBonus = submergedBonus;
    }

    /** Fired on join, on a gear change and when a piece breaks or is repaired. */
    @EventHandler
    public void onChanged(ActiveEffectsChangedEvent event) {
        Player player = event.player();
        double rank = effects.total(player, HelmetWaterRunesModule.RESPIRATION);
        layers.set(player, Attribute.OXYGEN_BONUS, HelmetWaterRunesModule.RESPIRATION,
                rank * oxygenPerRank, AttributeModifier.Operation.ADD_NUMBER);
        boolean affinity = effects.total(player, HelmetWaterRunesModule.AQUA_AFFINITY) > 0;
        layers.set(player, Attribute.SUBMERGED_MINING_SPEED, HelmetWaterRunesModule.AQUA_AFFINITY,
                affinity ? submergedBonus : 0, AttributeModifier.Operation.ADD_NUMBER);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        clear(event.getPlayer());
    }

    void clear(Player player) {
        layers.clear(player, Attribute.OXYGEN_BONUS, HelmetWaterRunesModule.RESPIRATION);
        layers.clear(player, Attribute.SUBMERGED_MINING_SPEED, HelmetWaterRunesModule.AQUA_AFFINITY);
    }
}
