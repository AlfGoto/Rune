package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * The Vampire Rune, seen by everyone near.
 *
 * <ul>
 *   <li>{@code vampire_aura} (every half second): two small red lights at the eyes, brighter at night, and a dark red
 *       mist at the feet. Only others see it: the vampire's own view stays clear.
 *   <li>{@code vampire_drain}: red drops fly from the mob to the player ({@code Particle.TRAIL}).
 *   <li>{@code vampire_burn}: smoke and embers on the player, and a hiss.
 *   <li>{@code vampire_bat_puff}: a puff of dark smoke where a bat comes back.
 * </ul>
 */
@AutoService(EffectLook.class)
public final class VampireLook implements EffectLook {

    private static final double SEE_RANGE = 40;

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        return Map.of(
                "vampire_aura", VampireLook::aura,
                "vampire_drain", VampireLook::drain,
                "vampire_burn", VampireLook::burn,
                "vampire_bat_puff", VampireLook::puff);
    }

    /** Everyone near except the vampire. */
    private static List<Player> others(Player vampire, Location at) {
        return at.getWorld().getPlayers().stream()
                .filter(p -> !p.equals(vampire) && p.getLocation().distanceSquared(at) <= SEE_RANGE * SEE_RANGE)
                .toList();
    }

    private static void aura(EffectUsedEvent event) {
        Player vampire = event.player();
        World world = vampire.getWorld();
        List<Player> seers = others(vampire, vampire.getLocation());
        if (seers.isEmpty()) {
            return;
        }
        Location eyes = vampire.getEyeLocation();
        boolean night = !world.isDayTime();
        Vector forward = eyes.getDirection().setY(0);
        forward = forward.lengthSquared() < 1e-6 ? new Vector(0, 0, 1) : forward.normalize();
        Vector side = forward.clone().crossProduct(new Vector(0, 1, 0)).normalize().multiply(0.11);
        Particle.DustOptions light = new Particle.DustOptions(Color.fromRGB(255, 20, 20), night ? 0.7f : 0.45f);
        for (int s = -1; s <= 1; s += 2) {
            Location eye = eyes.clone().add(forward.clone().multiply(0.26)).add(side.clone().multiply(s));
            world.spawnParticle(Particle.DUST, seers, vampire, eye.getX(), eye.getY(), eye.getZ(), night ? 2 : 1, 0, 0, 0, 0, light, true);
        }
        Particle.DustOptions mist = new Particle.DustOptions(Color.fromRGB(110, 8, 16), 1.3f);
        Location feet = vampire.getLocation();
        world.spawnParticle(Particle.DUST, seers, vampire, feet.getX(), feet.getY() + 0.1, feet.getZ(), 6, 0.35, 0.08, 0.35, 0, mist, true);
    }

    private static void drain(EffectUsedEvent event) {
        List<Location> path = event.path();
        Location from = path.getFirst();
        Location to = path.getLast();
        World world = from.getWorld();
        Particle.Trail drop = new Particle.Trail(to, Color.fromRGB(190, 10, 20), 8);
        for (int i = 0; i < 5; i++) {
            world.spawnParticle(Particle.TRAIL, from, 1, 0.15, 0.15, 0.15, 0, drop);
        }
        world.playSound(to, Sound.ENTITY_GENERIC_DRINK, 0.4f, 0.7f);
    }

    private static void burn(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.spawnParticle(Particle.LARGE_SMOKE, at, 6, 0.25, 0.5, 0.25, 0.02);
        world.spawnParticle(Particle.LAVA, at, 2, 0.25, 0.5, 0.25, 0);
        world.playSound(at, Sound.BLOCK_FIRE_EXTINGUISH, 0.5f, 1.2f);
    }

    private static void puff(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        world.spawnParticle(Particle.SMOKE, at, 14, 0.3, 0.3, 0.3, 0.03);
        world.playSound(at, Sound.ENTITY_BAT_TAKEOFF, 0.5f, 0.8f);
    }
}
