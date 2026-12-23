package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.google.auto.service.AutoService;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;

/** Turret arrows: one bow shot sound and a few small sparks at the muzzle, once per volley. */
@AutoService(EffectLook.class)
public final class TurretShotLook implements EffectLook {

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        return Map.of("turret_shot", TurretShotLook::play);
    }

    private static void play(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.ENTITY_ARROW_SHOOT, 0.8f, 1.1f);
        world.spawnParticle(Particle.CRIT, at, 5, 0.1, 0.1, 0.1, 0.05);
    }
}
