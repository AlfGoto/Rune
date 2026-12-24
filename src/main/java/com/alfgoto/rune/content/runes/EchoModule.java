package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.playerrunes.EchoRune;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.ActiveRunes;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/** The Echo Player Rune: Legendary, Active Runes fire a second time ({@link EchoRune}, docs/player-runes/echo.md). */
@AutoService(RuneModule.class)
public final class EchoModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                RunesModule.class,
                EffectsModule.class,
                ItemsModule.class,
                ActiveEffectsModule.class,
                HeartbeatModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var registered = RuneSpec.configured(ctx, EchoRune.ID)
                .rarity(Rarity.LEGENDARY)
                .fits(Set.of(Fit.PLAYER))
                .require("delay-seconds")
                .register();
        if (registered.isEmpty()) {
            return;
        }
        ActiveEffects effects = ctx.get(ActiveEffects.class);
        ActiveRunes activeRunes = ctx.get(ActiveRunes.class);
        int delayTicks = (int) Math.round(
                ctx.config().runeNumber(EchoRune.ID, "delay-seconds").orElseThrow() * 20);
        EchoRune echo = new EchoRune(
                activeRunes,
                ctx.get(ItemRegistry.class),
                player -> effects.total(player, EchoRune.ID) > 0,
                delayTicks);
        activeRunes.addListener(echo);
        ctx.listen(echo);
        ctx.get(Heartbeat.class).every(1, (player, active) -> echo.tick(player));
    }
}
