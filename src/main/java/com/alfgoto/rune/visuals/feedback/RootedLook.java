package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.google.auto.service.AutoService;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;

/** Rooted, while it is on: a ring of small roots around the feet, that everyone sees. No sound (it repeats). */
@AutoService(EffectLook.class)
public final class RootedLook implements EffectLook {

    private static final int ROOTS = 6;
    private static final double REACH = 0.6;

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        return Map.of("rooted", RootedLook::play);
    }

    private static void play(EffectUsedEvent event) {
        Location feet = event.center();
        World world = feet.getWorld();
        for (int i = 0; i < ROOTS; i++) {
            double angle = i * 2 * Math.PI / ROOTS;
            Location root = feet.clone().add(Math.cos(angle) * REACH, 0.1, Math.sin(angle) * REACH);
            world.spawnParticle(Particle.BLOCK, root, 3, 0.05, 0.05, 0.05, 0, Material.HANGING_ROOTS.createBlockData());
        }
    }
}
