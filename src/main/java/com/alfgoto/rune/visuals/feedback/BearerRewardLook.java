package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.bearers.BearerReward;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;

/** A Rune Bearer's Rune reaches a player: a chime and a burst of dust in the Rarity colour, like a good Cache. */
@AutoService(EffectLook.class)
public final class BearerRewardLook implements EffectLook {

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        Map<String, Consumer<EffectUsedEvent>> presets = new HashMap<>();
        for (Rarity rarity : Rarity.values()) {
            Color color = Color.fromRGB(rarity.color().value());
            presets.put(BearerReward.EFFECT_PREFIX + rarity.id(), event -> play(event, color));
        }
        return presets;
    }

    private static void play(EffectUsedEvent event, Color color) {
        Location at = event.center().clone().add(0, 1, 0);
        at.getWorld().spawnParticle(Particle.DUST, at, 40, 0.5, 0.8, 0.5, 0, new Particle.DustOptions(color, 1.5f));
        at.getWorld().spawnParticle(Particle.END_ROD, at, 10, 0.4, 0.6, 0.4, 0.05);
        at.getWorld().playSound(at, Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.4f);
        at.getWorld().playSound(at, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 1.2f);
    }
}
