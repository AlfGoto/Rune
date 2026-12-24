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
 * The Cursed Altar: dark red dust around it once a second during a fight; a low bell when it rises, a heartbeat when a
 * player pays, a roar on each wave, a deep thud when it breaks and a chime when it gives its Caches.
 */
@AutoService(EffectLook.class)
public final class CursedAltarLook implements EffectLook {

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        return Map.of(
                "cursed_altar_glow", event -> dust(event, 25),
                "cursed_altar_appear", event -> play(event, Sound.BLOCK_BELL_RESONATE, 2f, 0.5f),
                "cursed_altar_pay", event -> play(event, Sound.ENTITY_WARDEN_HEARTBEAT, 1f, 1f),
                "cursed_altar_wave", event -> play(event, Sound.ENTITY_WARDEN_ROAR, 0.5f, 0.8f),
                "cursed_altar_break", event -> play(event, Sound.BLOCK_END_PORTAL_FRAME_FILL, 1.5f, 0.5f),
                "cursed_altar_won", event -> play(event, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 2f, 0.6f));
    }

    private static void play(EffectUsedEvent event, Sound sound, float volume, float pitch) {
        dust(event, 40);
        Location at = event.center();
        at.getWorld().playSound(at, sound, volume, pitch);
    }

    private static void dust(EffectUsedEvent event, int count) {
        Location middle = event.center().clone().add(0, 1, 0);
        World world = middle.getWorld();
        Particle.DustOptions dust = new Particle.DustOptions(Color.fromRGB(Rarity.CURSED.color().value()), 1.5f);
        world.spawnParticle(Particle.DUST, middle, count, 0.8, 0.8, 0.8, 0, dust);
    }
}
