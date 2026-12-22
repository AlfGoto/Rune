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
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

/**
 * Chum: bits of bait fly in an arc from the player into the water, splash there, then particles rise from the new
 * Fishing Spot (they are sent with an upward speed, so no task is needed).
 */
@AutoService(EffectLook.class)
public final class ChumLook implements EffectLook {

    private static final int ARC_STEPS = 12;
    private static final double ARC_HEIGHT = 1.5;
    private static final int RISING = 24;

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        return Map.of("chum", ChumLook::chum);
    }

    private static void chum(EffectUsedEvent event) {
        Location water = event.center();
        World world = water.getWorld();
        Location hand = event.player().getEyeLocation().subtract(0, 0.4, 0);
        ItemStack bait = new ItemStack(Material.COD);
        Vector path = water.toVector().subtract(hand.toVector());
        for (int step = 1; step <= ARC_STEPS; step++) {
            double t = (double) step / ARC_STEPS;
            Location at = hand.clone()
                    .add(path.clone().multiply(t))
                    .add(0, Math.sin(Math.PI * t) * ARC_HEIGHT, 0);
            world.spawnParticle(Particle.ITEM, at, 2, 0.05, 0.05, 0.05, 0.01, bait);
        }
        world.playSound(hand, Sound.ENTITY_SNOWBALL_THROW, 1f, 0.6f);
        world.playSound(water, Sound.ENTITY_GENERIC_SPLASH, 0.8f, 1.2f);
        world.playSound(water, Sound.BLOCK_BUBBLE_COLUMN_UPWARDS_AMBIENT, 1.5f, 1f);
        world.spawnParticle(Particle.ITEM, water, 30, 0.8, 0.1, 0.8, 0.08, bait);
        for (int i = 0; i < RISING; i++) {
            double x = (i % 5 - 2) * 0.55;
            double z = (i / 5 - 2) * 0.55;
            // Count 0: the offset is a direction, the last number its speed.
            world.spawnParticle(Particle.END_ROD, water.clone().add(x, 0, z), 0, 0, 1, 0, 0.04 + (i % 3) * 0.03);
        }
    }
}
