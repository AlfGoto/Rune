package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.google.auto.service.AutoService;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/**
 * The Colossus Rune: a heavy footstep, a low stomp with a puff of smoke. Other players hear it (the radius of the
 * event is how far it carries); the Colossus does not hear their own steps twice.
 */
@AutoService(EffectLook.class)
public final class ColossusLook implements EffectLook {

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        return Map.of("colossus_step", ColossusLook::step);
    }

    private static void step(EffectUsedEvent event) {
        Location at = event.center();
        at.getWorld().spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, at, 2, 0.3, 0.05, 0.3, 0.01);
        double range = event.radius();
        for (Player other : at.getWorld().getPlayers()) {
            if (!other.equals(event.player()) && other.getLocation().distanceSquared(at) <= range * range) {
                other.playSound(at, Sound.ENTITY_IRON_GOLEM_STEP, 1.4f, 0.5f);
            }
        }
    }
}
