package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.google.auto.service.AutoService;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;

/** The Heavy Hand Rune: a heavy, low hit sound and a crack of dust on the mob. */
@AutoService(EffectLook.class)
public final class HeavyHandLook implements EffectLook {

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        return Map.of("heavy_hand", event -> {
            Location at = event.center();
            World world = at.getWorld();
            world.spawnParticle(Particle.BLOCK, at, 14, 0.3, 0.1, 0.3, 0, Material.DIRT.createBlockData());
            world.playSound(at, Sound.ENTITY_IRON_GOLEM_ATTACK, 0.8f, 0.6f);
        });
    }
}
