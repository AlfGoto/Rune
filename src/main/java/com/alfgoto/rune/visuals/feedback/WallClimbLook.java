package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.google.auto.service.AutoService;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;

/**
 * Wall Climb: on the grab, a puff of the wall's own block and a spider step. While going up, a few crumbs and a
 * quieter step. A radius above 0 is the grab.
 */
@AutoService(EffectLook.class)
public final class WallClimbLook implements EffectLook {

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        return Map.of("wall_climb", WallClimbLook::play);
    }

    private static void play(EffectUsedEvent event) {
        boolean grab = event.radius() > 0;
        Location at = event.center().add(0, 1, 0);
        World world = at.getWorld();
        for (Block wall : event.blocks()) {
            // Half way to the wall: its face, not the middle of the player.
            Location face = at.clone().add(
                    (wall.getX() + 0.5 - at.getX()) / 2, 0, (wall.getZ() + 0.5 - at.getZ()) / 2);
            world.spawnParticle(Particle.BLOCK, face, grab ? 12 : 3, 0.1, 0.4, 0.1, 0, wall.getBlockData());
        }
        world.playSound(at, Sound.ENTITY_SPIDER_STEP, grab ? 0.8f : 0.3f, grab ? 0.9f : 1.3f);
    }
}
