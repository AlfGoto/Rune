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

/** Echo: a soft amethyst chime and one ring of pale dust around the player, so they see the second use was Echo. */
@AutoService(EffectLook.class)
public final class EchoLook implements EffectLook {

    private static final int POINTS = 20;
    private static final double RADIUS = 1.1;
    private static final Particle.DustOptions PALE = new Particle.DustOptions(Color.fromRGB(216, 190, 255), 0.9f);

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        return Map.of("echo", EchoLook::play);
    }

    private static void play(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 0.8f);
        world.playSound(at, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 0.6f, 1.2f);
        // At the waist: low enough to stay out of the player's eyes.
        for (int i = 0; i < POINTS; i++) {
            double angle = 2 * Math.PI * i / POINTS;
            world.spawnParticle(
                    Particle.DUST,
                    at.clone().add(Math.cos(angle) * RADIUS, 0.9, Math.sin(angle) * RADIUS),
                    1,
                    0,
                    0,
                    0,
                    0,
                    PALE);
        }
    }
}
