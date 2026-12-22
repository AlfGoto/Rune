package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.google.auto.service.AutoService;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.Sound;

/** A Cache that came while moving: a vault eject and an amethyst chime, heard by its player only. */
@AutoService(EffectLook.class)
public final class MovementCacheLook implements EffectLook {

    @Override
    public Map<String, Consumer<EffectUsedEvent>> presets() {
        return Map.of("movement_cache", MovementCacheLook::play);
    }

    private static void play(EffectUsedEvent event) {
        Location at = event.center();
        event.player().playSound(at, Sound.BLOCK_VAULT_EJECT_ITEM, 0.8f, 1.2f);
        event.player().playSound(at, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.0f, 1.2f);
    }
}
