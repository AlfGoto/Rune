package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import java.util.Map;
import java.util.function.Consumer;

/**
 * The particles and sounds of one feature. A new effect is a new class in this package, tagged
 * {@code @AutoService(EffectLook.class)}: {@link EffectPresets} finds it, so no shared file changes (ADR 0004).
 */
public interface EffectLook {

    /** Effect id to what it plays. An id used twice stops the plugin. */
    Map<String, Consumer<EffectUsedEvent>> presets();
}
