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
 * The Gambler Rune: a die sound tells the luck of the hit (the event's radius, 0 to 1): low and flat for a bad roll,
 * high and bright for a good one. A roll near the maximum (radius 1) gets a burst of gold. A miss is a dull thud.
 */
@AutoService(EffectLook.class)
public final class GamblerLook implements EffectLook {

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        return Map.of("gambler", this::roll, "gambler_miss", this::miss);
    }

    private void roll(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        double luck = event.radius();
        float pitch = (float) (0.5 + 1.5 * luck);
        world.playSound(at, Sound.BLOCK_NOTE_BLOCK_BIT, 0.6f, pitch);
        if (luck >= 1) {
            world.spawnParticle(Particle.WAX_ON, at, 12, 0.3, 0.4, 0.3, 0.3);
            world.playSound(at, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.7f, 1.8f);
        }
    }

    private void miss(EffectUsedEvent event) {
        Location at = event.center();
        at.getWorld().playSound(at, Sound.BLOCK_NOTE_BLOCK_BASS, 0.6f, 0.5f);
        at.getWorld().spawnParticle(Particle.SMOKE, at, 4, 0.2, 0.3, 0.2, 0.01);
    }
}
