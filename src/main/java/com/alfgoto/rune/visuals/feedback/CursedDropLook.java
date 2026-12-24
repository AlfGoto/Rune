package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;

/**
 * A Wither drops its Cursed Cache: a column of souls and dark red dust where it died, with a low bell heard far
 * around.
 */
@AutoService(EffectLook.class)
public final class CursedDropLook implements EffectLook {

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        return Map.of("cursed_drop", CursedDropLook::play);
    }

    private static void play(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        Location middle = at.clone().add(0, 1.5, 0);
        Particle.DustOptions dust = new Particle.DustOptions(Color.fromRGB(Rarity.CURSED.color().value()), 2f);
        world.spawnParticle(Particle.DUST, middle, 60, 0.3, 1.5, 0.3, 0, dust);
        world.spawnParticle(Particle.SOUL, middle, 20, 0.3, 1.2, 0.3, 0.02);
        world.playSound(at, Sound.BLOCK_BELL_RESONATE, 2f, 0.6f);
    }
}
