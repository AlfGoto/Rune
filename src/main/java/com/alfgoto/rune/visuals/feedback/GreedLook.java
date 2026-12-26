package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.google.auto.service.AutoService;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;

/** The Greed Rune: when it multiplies the drops of a block, a few green sparks and an orb chime. Placeholder look. */
@AutoService(EffectLook.class)
public final class GreedLook implements EffectLook {

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        return Map.of("greed", GreedLook::sparks);
    }

    private static void sparks(EffectUsedEvent event) {
        Location at = event.center();
        at.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, at, 6, 0.3, 0.3, 0.3, 0);
        at.getWorld().playSound(at, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.4f, 1.6f);
    }
}
