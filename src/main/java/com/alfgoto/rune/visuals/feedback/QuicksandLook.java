package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.quicksand.Swallows;
import com.google.auto.service.AutoService;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;

/**
 * Quicksand: sand dust spiralling to the centre of the circle, a slow sand sound as each mob sinks, a small bubble of
 * dust where it waits under the ground, and a burst of sand when it comes back.
 */
@AutoService(EffectLook.class)
public final class QuicksandLook implements EffectLook {

    private static final int ARMS = 4;
    private static final int POINTS = 5;

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        return Map.of(
                Swallows.OPEN, QuicksandLook::open,
                Swallows.SWIRL, QuicksandLook::swirl,
                Swallows.SINK, QuicksandLook::sink,
                Swallows.UNDER, QuicksandLook::under,
                Swallows.OUT, QuicksandLook::out);
    }

    private static BlockData sand() {
        return Material.SAND.createBlockData();
    }

    private static void open(EffectUsedEvent event) {
        Location at = event.center();
        at.getWorld().playSound(at, Sound.BLOCK_SAND_BREAK, 1f, 0.5f);
    }

    /** The points move to the centre and turn with the world time. */
    private static void swirl(EffectUsedEvent event) {
        Location center = event.center();
        World world = center.getWorld();
        double radius = event.radius();
        long time = world.getFullTime();
        BlockData data = sand();
        for (int arm = 0; arm < ARMS; arm++) {
            for (int point = 0; point < POINTS; point++) {
                double out = radius - (time * 0.15 + point * radius / POINTS) % radius;
                double angle = arm * 2 * Math.PI / ARMS + time * 0.06 - out * 0.6;
                world.spawnParticle(Particle.FALLING_DUST,
                        center.clone().add(Math.cos(angle) * out, 0.35, Math.sin(angle) * out), 1, data);
            }
        }
    }

    private static void sink(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.spawnParticle(Particle.BLOCK, at.clone().add(0, 0.2, 0), 14, 0.35, 0.1, 0.35, sand());
        world.playSound(at, Sound.BLOCK_SAND_STEP, 1f, 0.5f);
    }

    private static void under(EffectUsedEvent event) {
        Location at = event.center().add(0, 0.15, 0);
        World world = at.getWorld();
        world.spawnParticle(Particle.BLOCK, at, 6, 0.15, 0.05, 0.15, sand());
        world.playSound(at, Sound.BLOCK_SAND_HIT, 0.3f, 0.6f);
    }

    private static void out(EffectUsedEvent event) {
        Location at = event.center().add(0, 0.2, 0);
        World world = at.getWorld();
        world.spawnParticle(Particle.BLOCK, at, 40, 0.4, 0.5, 0.4, 0.15, sand());
        world.playSound(at, Sound.BLOCK_SAND_BREAK, 1f, 0.8f);
    }
}
