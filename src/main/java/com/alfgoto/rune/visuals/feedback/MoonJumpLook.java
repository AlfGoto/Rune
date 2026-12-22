package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.google.auto.service.AutoService;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;

/** Moon Jump: a ring of white glints where the player left the ground, and a soft high chime. */
@AutoService(EffectLook.class)
public final class MoonJumpLook implements EffectLook {

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        return Map.of("moon_jump", MoonJumpLook::play);
    }

    private static void play(EffectUsedEvent event) {
        Location at = event.center().add(0, 0.1, 0);
        World world = at.getWorld();
        EffectPresets.ring(world, at, 0.6, Particle.END_ROD);
        world.playSound(at, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.5f, 1.8f);
    }
}
