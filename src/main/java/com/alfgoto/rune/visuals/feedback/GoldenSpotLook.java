package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.google.auto.service.AutoService;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;

/**
 * The Golden Spot: a bell, a fanfare and a burst of gold when the spot turns gold, then (twice a second) a double gold
 * ring, gold sparks rising from the water and splashes, instead of the usual spot look.
 */
@AutoService(EffectLook.class)
public final class GoldenSpotLook implements EffectLook {

    private static final Particle.DustOptions GOLD = new Particle.DustOptions(Color.fromRGB(0xFF, 0xC8, 0x1E), 1.3f);

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        return Map.of("golden_spot_new", GoldenSpotLook::start, "golden_spot", GoldenSpotLook::beat);
    }

    private static void start(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        // A volume above 1 carries further: heard about 48 blocks away.
        world.playSound(at, Sound.BLOCK_BELL_RESONATE, 3f, 1.2f);
        world.playSound(at, Sound.UI_TOAST_CHALLENGE_COMPLETE, 3f, 1f);
        world.playSound(at, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 3f, 0.8f);
        world.spawnParticle(Particle.TOTEM_OF_UNDYING, at.clone().add(0, 0.5, 0), 60, 0.4, 0.4, 0.4, 0.35);
        world.spawnParticle(Particle.WAX_ON, at.clone().add(0, 1, 0), 40, 1.0, 0.8, 1.0, 4);
    }

    private static void beat(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        double radius = event.radius();
        for (int i = 0; i < 20; i++) {
            double angle = 2 * Math.PI * i / 20;
            double x = Math.cos(angle) * radius;
            double z = Math.sin(angle) * radius;
            world.spawnParticle(Particle.DUST, at.clone().add(x, 0.1, z), 1, 0, 0, 0, 0, GOLD);
            world.spawnParticle(Particle.DUST, at.clone().add(x, 0.6, z), 1, 0, 0, 0, 0, GOLD);
        }
        world.spawnParticle(Particle.WAX_ON, at.clone().add(0, 0.8, 0), 10, radius / 2, 0.6, radius / 2, 2);
        world.spawnParticle(Particle.FISHING, at, 8, radius / 2, 0, radius / 2, 0.02);
        world.spawnParticle(Particle.SPLASH, at.clone().add(0, 0.1, 0), 8, radius / 2, 0, radius / 2, 0);
    }
}
