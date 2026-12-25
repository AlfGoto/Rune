package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.google.auto.service.AutoService;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.Particle;

/**
 * Overdrive, for each block mined by hand: the tool smokes and sparks (at the player's hand), more at each Rank. The event radius is the
 * price (1, 2 or 3), so it is the number of smoke puffs and sparks. No sound (it repeats).
 */
@AutoService(EffectLook.class)
public final class OverdriveLook implements EffectLook {

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        return Map.of("overdrive", OverdriveLook::play);
    }

    private static void play(EffectUsedEvent event) {
        Location at = event.center();
        int rank = Math.max(1, (int) Math.round(event.radius()));
        at.getWorld().spawnParticle(Particle.SMOKE, at, 3 * rank, 0.3, 0.3, 0.3, 0.01);
        at.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, at, 4 * rank, 0.3, 0.3, 0.3, 0.1);
    }
}
