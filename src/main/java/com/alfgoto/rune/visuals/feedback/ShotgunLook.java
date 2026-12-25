package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.google.auto.service.AutoService;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;

/** The Shotgun Rune: a deep blast and a small push of smoke at the wand. (The beams are the wand's own look.) */
@AutoService(EffectLook.class)
public final class ShotgunLook implements EffectLook {

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        return Map.of("shotgun", event -> {
            Location at = event.center().add(event.center().getDirection().multiply(1.2));
            at.getWorld().spawnParticle(Particle.SMOKE, at, 10, 0.12, 0.12, 0.12, 0.03);
            at.getWorld().spawnParticle(Particle.EXPLOSION, at, 1);
            at.getWorld().playSound(at, Sound.ENTITY_GENERIC_EXPLODE, 0.5f, 1.6f);
        });
    }
}
