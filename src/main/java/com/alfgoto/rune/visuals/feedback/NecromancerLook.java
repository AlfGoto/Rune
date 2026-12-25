package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.google.auto.service.AutoService;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;

/**
 * The Necromancer Rune. {@code necromancer_rise}: soul flames and a low moan where a mob rises. {@code necromancer_ally}
 * (each beat, at the mob): blue soul flames on it and a thread of souls that flies to its owner. {@code
 * necromancer_traitor}: red flames. {@code necromancer_crumble}: soul smoke and a dull crumble.
 */
@AutoService(EffectLook.class)
public final class NecromancerLook implements EffectLook {

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        return Map.of(
                "necromancer_rise", event -> {
                    Location at = event.center();
                    World world = at.getWorld();
                    world.spawnParticle(Particle.SOUL_FIRE_FLAME, at, 25, 0.4, 0.6, 0.4, 0.03);
                    world.playSound(at, Sound.ENTITY_ZOMBIE_VILLAGER_CURE, 0.5f, 0.6f);
                },
                "necromancer_ally", event -> {
                    Location at = event.center();
                    World world = at.getWorld();
                    world.spawnParticle(Particle.SOUL_FIRE_FLAME, at, 3, 0.3, 0.5, 0.3, 0.01);
                    Location owner = event.player().getLocation().add(0, 1, 0);
                    if (owner.getWorld().equals(world)) {
                        world.spawnParticle(
                                Particle.TRAIL,
                                at,
                                1,
                                0,
                                0,
                                0,
                                0,
                                new Particle.Trail(owner, Color.fromRGB(80, 180, 255), 12));
                    }
                },
                "necromancer_traitor", event -> {
                    Location at = event.center();
                    at.getWorld().spawnParticle(Particle.FLAME, at, 4, 0.3, 0.5, 0.3, 0.01);
                    at.getWorld()
                            .spawnParticle(
                                    Particle.DUST, at, 3, 0.3, 0.5, 0.3, new Particle.DustOptions(Color.RED, 1.2f));
                },
                "necromancer_crumble", event -> {
                    Location at = event.center();
                    at.getWorld().spawnParticle(Particle.SOUL, at, 12, 0.3, 0.5, 0.3, 0.02);
                    at.getWorld().playSound(at, Sound.BLOCK_SOUL_SAND_BREAK, 0.7f, 0.7f);
                });
    }
}
