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
 * Charged Jump. While charging: a ring at the feet that grows (radius 0.5 to 1.5), and a note that rises with it. The
 * takeoff: a burst of wind, where the radius is the blocks gained (the higher, the louder).
 */
@AutoService(EffectLook.class)
public final class ChargedJumpLook implements EffectLook {

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        return Map.of("charged_jump_charge", ChargedJumpLook::charge, "charged_jump", ChargedJumpLook::takeoff);
    }

    private static void charge(EffectUsedEvent event) {
        Location at = event.center().add(0, 0.1, 0);
        World world = at.getWorld();
        EffectPresets.ring(world, at, event.radius(), Particle.WAX_OFF);
        float pitch = (float) Math.min(2, 0.5 + (event.radius() - 0.5) * 1.5);
        world.playSound(at, Sound.BLOCK_NOTE_BLOCK_BIT, 0.6f, pitch);
    }

    private static void takeoff(EffectUsedEvent event) {
        Location at = event.center().add(0, 0.1, 0);
        World world = at.getWorld();
        float power = (float) Math.min(1, event.radius() / 40);
        EffectPresets.ring(world, at, 0.8 + power, Particle.CLOUD);
        world.spawnParticle(Particle.GUST, at, 1);
        world.playSound(at, Sound.ENTITY_WIND_CHARGE_WIND_BURST, 0.8f + power, 1.4f - 0.6f * power);
        world.playSound(at, Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 0.5f + power, 1f);
    }
}
