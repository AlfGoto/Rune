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
 * Opening a Cursed Cache: souls and dark red dust rise around the player, with a warden heartbeat and a low curse
 * that players near hear too. The reel itself is darker on its own (visuals.caches).
 */
@AutoService(EffectLook.class)
public final class CursedCacheLook implements EffectLook {

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        return Map.of("cursed_cache", CursedCacheLook::play);
    }

    private static void play(EffectUsedEvent event) {
        Location at = event.center();
        World world = at.getWorld();
        Location middle = at.clone().add(0, 1, 0);
        Particle.DustOptions dust = new Particle.DustOptions(Color.fromRGB(Rarity.CURSED.color().value()), 1.5f);
        world.spawnParticle(Particle.DUST, middle, 40, 0.5, 0.8, 0.5, 0, dust);
        world.spawnParticle(Particle.SOUL, middle, 12, 0.4, 0.6, 0.4, 0.03);
        world.playSound(at, Sound.ENTITY_WARDEN_HEARTBEAT, 1f, 0.8f);
        world.playSound(at, Sound.ENTITY_ELDER_GUARDIAN_CURSE, 0.3f, 0.7f);
    }
}
