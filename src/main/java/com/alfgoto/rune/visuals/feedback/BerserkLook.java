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

/** The Berserk Rune: a red pulse around the player, with a low heartbeat. The module fires it faster as health drops. */
@AutoService(EffectLook.class)
public final class BerserkLook implements EffectLook {

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        return Map.of("berserk", BerserkLook::pulse);
    }

    private static void pulse(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        Particle.DustOptions red = new Particle.DustOptions(Color.fromRGB(200, 20, 20), 1.2f);
        world.spawnParticle(Particle.DUST, at, 14, 0.5, 0.7, 0.5, 0, red);
        world.playSound(at, Sound.ENTITY_WARDEN_HEARTBEAT, 0.6f, 1.0f);
    }
}
