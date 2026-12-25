package com.alfgoto.rune.gameplay.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * Provides the {@link Echoes} service, so any trigger (Rune, Trait, Player Rune) can call it. The Echo Rune itself
 * is registered by {@code EchoModule}.
 */
@AutoService(RuneModule.class)
public final class EchoesModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, ActiveEffectsModule.class, HeartbeatModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ActiveEffects effects = ctx.get(ActiveEffects.class);
        int delayTicks = (int) Math.round(
                ctx.config().runeNumber(Echoes.ID, "delay-seconds").orElseThrow() * 20);
        Echoes echoes =
                ctx.provide(Echoes.class, new Echoes(player -> effects.total(player, Echoes.ID) > 0, delayTicks));
        ctx.listen(echoes);
        ctx.get(ActiveRunes.class).echoWith(echoes);
        ctx.get(Heartbeat.class).every(1, (player, active) -> echoes.tick(player));
    }
}
