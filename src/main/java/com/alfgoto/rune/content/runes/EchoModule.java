package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.ActiveRunes;
import com.alfgoto.rune.gameplay.runes.Echoes;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * The Echo Player Rune: Legendary, Active Runes fire a second time. This module provides the {@link Echoes} service
 * that every trigger of an Active Rune calls (docs/services/echoes.md, docs/player-runes/echo.md).
 */
@AutoService(RuneModule.class)
public final class EchoModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, ActiveEffectsModule.class, HeartbeatModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneSpec.configured(ctx, Echoes.ID)
                .rarity(Rarity.LEGENDARY)
                .fits(Set.of(Fit.PLAYER))
                .require("delay-seconds")
                .register();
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
