package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.google.auto.service.AutoService;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;

/** Turret rockets: one crossbow shot, one rocket launch and a little smoke at the muzzle, once per volley. */
@AutoService(EffectLook.class)
public final class TurretRocketLook implements EffectLook {

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        return Map.of("turret_rocket", TurretRocketLook::play);
    }

    private static void play(EffectUsedEvent event) {
        Location at = event.center();
        at.getWorld().playSound(at, Sound.ITEM_CROSSBOW_SHOOT, 0.9f, 1.0f);
        at.getWorld().playSound(at, Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 0.8f, 1.0f);
        at.getWorld().spawnParticle(Particle.SMOKE, at, 6, 0.1, 0.1, 0.1, 0.02);
    }
}
