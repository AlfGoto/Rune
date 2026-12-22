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
 * Lava fishing. A Nether Fishing Spot is a ring of blue soul flames (easy to see on orange lava) with lava pops and a
 * little smoke. The bobber: a wake of small flames, a splash and a pop on a bite, smoke and a hiss when it burns.
 */
@AutoService(EffectLook.class)
public final class LavaFishingLook implements EffectLook {

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        return Map.of(
                "fishing_spot_nether", LavaFishingLook::spot,
                "fishing_spot_new_nether", LavaFishingLook::spotNew,
                "lava_bobber_wake", LavaFishingLook::wake,
                "lava_bobber_bite", LavaFishingLook::bite,
                "lava_bobber_burn", LavaFishingLook::burn);
    }

    private static void spot(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        double radius = event.radius();
        for (int i = 0; i < 16; i++) {
            double angle = 2 * Math.PI * i / 16;
            world.spawnParticle(Particle.SOUL_FIRE_FLAME,
                    at.clone().add(Math.cos(angle) * radius, 0.1, Math.sin(angle) * radius), 1, 0, 0, 0, 0);
        }
        world.spawnParticle(Particle.LAVA, at, 2, radius / 2, 0, radius / 2, 0);
        world.spawnParticle(Particle.SMOKE, at.clone().add(0, 0.3, 0), 6, radius / 2, 0.1, radius / 2, 0.01);
    }

    private static void spotNew(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.spawnParticle(Particle.LAVA, at, 15, 0.8, 0.1, 0.8, 0);
        world.spawnParticle(Particle.SOUL_FIRE_FLAME, at.clone().add(0, 0.2, 0), 20, 0.8, 0.1, 0.8, 0.02);
        world.playSound(at, Sound.BLOCK_LAVA_POP, 1.0f, 0.8f);
        world.playSound(at, Sound.ITEM_BUCKET_EMPTY_LAVA, 0.4f, 1.4f);
    }

    private static void wake(EffectUsedEvent event) {
        Location at = event.center();
        at.getWorld().spawnParticle(Particle.SMALL_FLAME, at.clone().add(0, 0.1, 0), 3, 0.08, 0, 0.08, 0.01);
    }

    private static void bite(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.spawnParticle(Particle.LAVA, at, 8, 0.2, 0, 0.2, 0);
        world.spawnParticle(Particle.FLAME, at.clone().add(0, 0.1, 0), 20, 0.15, 0.05, 0.15, 0.05);
        world.playSound(at, Sound.ENTITY_FISHING_BOBBER_SPLASH, 0.7f, 0.7f);
        world.playSound(at, Sound.BLOCK_LAVA_POP, 1.0f, 1.2f);
    }

    private static void burn(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.spawnParticle(Particle.LARGE_SMOKE, at, 8, 0.1, 0.1, 0.1, 0.01);
        world.spawnParticle(Particle.FLAME, at, 8, 0.1, 0.1, 0.1, 0.02);
        world.playSound(at, Sound.BLOCK_LAVA_EXTINGUISH, 0.8f, 1.2f);
    }
}
