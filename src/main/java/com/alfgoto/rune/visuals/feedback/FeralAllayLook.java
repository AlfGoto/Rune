package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.google.auto.service.AutoService;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;

/** Feral Allay: a bite. Red flecks (the eyes) and dark smoke, with a low snap. */
@AutoService(EffectLook.class)
public final class FeralAllayLook implements EffectLook {

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        return Map.of("allay_feral", event -> {
            Location at = event.center();
            var world = at.getWorld();
            world.spawnParticle(Particle.DUST, at, 6, 0.25, 0.25, 0.25, 0, new Particle.DustOptions(Color.RED, 1.2f));
            world.spawnParticle(Particle.SMOKE, at, 10, 0.3, 0.3, 0.3, 0.02);
            world.playSound(at, Sound.ENTITY_ALLAY_HURT, 0.8f, 0.6f);
        });
    }
}
