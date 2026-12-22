package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.google.auto.service.AutoService;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;

/** Take-off: a rocket roar, flames and smoke under the feet, then flames left behind on the way up. */
@AutoService(EffectLook.class)
public final class TakeOffLook implements EffectLook {

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        return Map.of("take_off", TakeOffLook::launch, "take_off_trail", TakeOffLook::trail);
    }

    private static void launch(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.playSound(at, Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 1.5f, 0.7f);
        world.playSound(at, Sound.ITEM_FIRECHARGE_USE, 1f, 0.8f);
        world.playSound(at, Sound.ENTITY_WIND_CHARGE_WIND_BURST, 1f, 0.6f);
        world.spawnParticle(Particle.FLAME, at, 40, 0.3, 0.1, 0.3, 0.08);
        world.spawnParticle(Particle.LARGE_SMOKE, at, 12, 0.4, 0.1, 0.4, 0.03);
    }

    private static void trail(EffectUsedEvent event) {
        Location at = event.center();
        at.getWorld().spawnParticle(Particle.FLAME, at, 6, 0.15, 0.3, 0.15, 0.01);
        at.getWorld().spawnParticle(Particle.SMOKE, at, 4, 0.15, 0.3, 0.15, 0.01);
    }
}
