package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.google.auto.service.AutoService;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;

/** Dash Rune in a boat (a splash and a gust) and on a mount (a kick of dust under its feet). */
@AutoService(EffectLook.class)
public final class DashRideLook implements EffectLook {

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        return Map.of("dash_boat", DashRideLook::boat, "dash_mount", DashRideLook::mount);
    }

    private static void boat(EffectUsedEvent event) {
        Location at = event.center().add(0, 0.2, 0);
        World world = at.getWorld();
        world.playSound(at, Sound.ENTITY_BREEZE_SHOOT, 0.8f, 1.2f);
        world.playSound(at, Sound.ENTITY_GENERIC_SPLASH, 0.8f, 1.1f);
        world.spawnParticle(Particle.SPLASH, at, 60, 0.6, 0.1, 0.6, 0.1);
        world.spawnParticle(Particle.CLOUD, at, 12, 0.4, 0.1, 0.4, 0.05);
    }

    private static void mount(EffectUsedEvent event) {
        Location at = event.center().add(0, 0.1, 0);
        World world = at.getWorld();
        world.playSound(at, Sound.ENTITY_BREEZE_JUMP, 0.8f, 0.9f);
        world.playSound(at, Sound.ENTITY_CAMEL_DASH, 0.6f, 1.2f);
        world.spawnParticle(Particle.DUST_PLUME, at, 25, 0.5, 0.1, 0.5, 0.05);
        world.spawnParticle(Particle.SMALL_GUST, at.clone().add(0, 0.8, 0), 4, 0.4, 0.3, 0.4, 0);
    }
}
