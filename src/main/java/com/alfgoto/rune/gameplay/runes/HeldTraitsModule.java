package com.alfgoto.rune.gameplay.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.google.auto.service.AutoService;
import java.util.Set;

/** Held-tool effects (mining penalties, water stride): the {@link HeldTraits} service and its timer. */
@AutoService(RuneModule.class)
public final class HeldTraitsModule implements RuneModule {

    /** Checks every 2 ticks (10 times a second). */
    private static final int PERIOD_TICKS = 2;

    private HeldTraits held;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, ActiveEffectsModule.class, HeartbeatModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        held = ctx.provide(HeldTraits.class, new HeldTraits(ctx.plugin(), ctx.get(ActiveEffects.class)));
        ctx.get(Heartbeat.class).every(PERIOD_TICKS, (player, active) -> held.tick(player));
    }

    @Override
    public void disable() {
        if (held != null) {
            held.clear();
        }
    }
}
