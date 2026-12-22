package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.google.auto.service.AutoService;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;

/**
 * Icarus in the air: a few white and sun-burnt amber feather specks and drops of wax left just behind the flyer (out
 * of the first-person view). No sound: it plays for the whole flight.
 */
@AutoService(EffectLook.class)
public final class IcarusLook implements EffectLook {

    /** How far behind the flyer the specks start, in blocks. */
    private static final double BEHIND = 1.2;

    private static final Particle.DustOptions FEATHER = new Particle.DustOptions(Color.fromRGB(0xF4F1E8), 1.1f);
    private static final Particle.DustOptions BURNT = new Particle.DustOptions(Color.fromRGB(0xE8A33A), 0.9f);

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        return Map.of("icarus_flight", IcarusLook::flight);
    }

    private static void flight(EffectUsedEvent event) {
        Location at = event.center();
        Location behind = at.subtract(at.getDirection().multiply(BEHIND));
        World world = behind.getWorld();
        world.spawnParticle(Particle.DUST, behind, 3, 0.6, 0.15, 0.6, 0, FEATHER);
        world.spawnParticle(Particle.DUST, behind, 1, 0.8, 0.15, 0.8, 0, BURNT);
        world.spawnParticle(Particle.FALLING_HONEY, behind, 1, 0.5, 0.1, 0.5, 0);
    }
}
