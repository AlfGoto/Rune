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

/**
 * The Glass Rune: a hit throws a few glass shards off the mob with a high, light tinkle. A Glass player hit by an entity
 * sheds more shards with a lower, heavier crack.
 */
@AutoService(EffectLook.class)
public final class GlassLook implements EffectLook {

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        return Map.of(
                "glass", event -> shards(event, 6, 0.35f, 1.8f),
                "glass_hurt", event -> shards(event, 18, 0.7f, 0.8f));
    }

    private static void shards(EffectUsedEvent event, int count, float volume, float pitch) {
        Location at = event.center();
        World world = at.getWorld();
        world.spawnParticle(Particle.BLOCK, at, count, 0.25, 0.4, 0.25, 0, Material.GLASS.createBlockData());
        world.playSound(at, Sound.BLOCK_GLASS_BREAK, volume, pitch);
    }
}
