package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.content.runes.VeinstrikeModule;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.util.Vector;

/**
 * Veinstrike: a vein of ore lights up between the mobs. {@code veinstrike_link}: a crooked crack of gold dust turning
 * red from chest to chest, with 3 bright gold sparks racing to the next mob (12 particles in all).
 * {@code veinstrike_hit}: a burst on the mob and an amethyst note, higher at each ring (the event radius).
 */
@AutoService(EffectLook.class)
public final class VeinstrikeLook implements EffectLook {

    private static final int DUSTS = 9;
    private static final int SPARKS = 3;
    /** How far the crack bends from the straight line, in blocks. */
    private static final double BEND = 0.22;

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        return Map.of("veinstrike_link", VeinstrikeLook::link, "veinstrike_hit", VeinstrikeLook::hit);
    }

    private static void link(EffectUsedEvent event) {
        List<Location> path = event.path();
        Location from = path.getFirst();
        Location to = path.getLast();
        World world = from.getWorld();
        Vector line = to.toVector().subtract(from.toVector());
        Vector side = line.getCrossProduct(new Vector(0, 1, 0));
        side = side.lengthSquared() < 1e-6 ? new Vector(1, 0, 0) : side.normalize();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Particle.DustTransition vein =
                new Particle.DustTransition(Color.fromRGB(255, 196, 37), Color.fromRGB(176, 30, 24), 1.0f);
        for (int i = 0; i < DUSTS; i++) {
            double t = (i + 0.5) / DUSTS;
            // Sharp turns to one side then the other, like a crack in stone.
            double bend = (i % 2 == 0 ? 1 : -1) * random.nextDouble(BEND / 2, BEND);
            Location at = from.clone()
                    .add(line.clone().multiply(t))
                    .add(side.clone().multiply(bend))
                    .add(0, random.nextDouble(-BEND / 2, BEND / 2), 0);
            world.spawnParticle(Particle.DUST_COLOR_TRANSITION, at, 1, 0, 0, 0, 0, vein);
        }
        Particle.Trail spark =
                new Particle.Trail(to, Color.fromRGB(255, 224, 90), VeinstrikeModule.RING_TICKS);
        for (int i = 0; i < SPARKS; i++) {
            world.spawnParticle(Particle.TRAIL, from, 1, 0.08, 0.08, 0.08, 0, spark);
        }
    }

    private static void hit(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.spawnParticle(Particle.CRIT, at, 6, 0.2, 0.3, 0.2, 0.15);
        world.spawnParticle(Particle.WAX_ON, at, 4, 0.3, 0.35, 0.3, 0.5);
        float pitch = (float) Math.min(2.0, 0.7 + 0.15 * event.radius());
        world.playSound(at, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.0f, pitch);
    }
}
