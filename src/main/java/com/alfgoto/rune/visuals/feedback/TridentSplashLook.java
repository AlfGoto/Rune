package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.google.auto.service.AutoService;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;

/**
 * A Trident breaks a Fishing Spot: a loud double splash, a tall burst of water and foam, and a ring of spray on the
 * edge of the spot.
 */
@AutoService(EffectLook.class)
public final class TridentSplashLook implements EffectLook {

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        return Map.of("trident_fishing_splash", TridentSplashLook::splash);
    }

    private static void splash(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        double radius = event.radius();
        world.playSound(at, Sound.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 2f, 0.7f);
        world.playSound(at, Sound.ENTITY_GENERIC_SPLASH, 2f, 0.6f);
        world.playSound(at, Sound.ITEM_TRIDENT_HIT_GROUND, 1f, 0.8f);
        world.spawnParticle(Particle.SPLASH, at.clone().add(0, 0.2, 0), 250, radius / 2, 0.2, radius / 2, 0.2);
        world.spawnParticle(Particle.BUBBLE_POP, at.clone().add(0, 0.8, 0), 60, 0.3, 0.8, 0.3, 0.05);
        world.spawnParticle(Particle.CLOUD, at.clone().add(0, 0.6, 0), 30, 0.2, 0.6, 0.2, 0.08);
        for (int i = 0; i < 24; i++) {
            double angle = 2 * Math.PI * i / 24;
            Location edge = at.clone().add(Math.cos(angle) * radius, 0.2, Math.sin(angle) * radius);
            world.spawnParticle(Particle.SPLASH, edge, 8, 0.1, 0.1, 0.1, 0.1);
        }
    }
}
