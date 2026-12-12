package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/** Plays the preset of an effect when Gameplay says it was used. */
public final class EffectFeedback implements Listener {

    private final EffectPresets presets = new EffectPresets();

    @EventHandler
    public void onEffectUsed(EffectUsedEvent event) {
        presets.play(event);
    }
}
