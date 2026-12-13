package com.alfgoto.rune.gameplay.playerrunes;

import com.alfgoto.rune.foundations.displays.PrivateDisplays;
import com.alfgoto.rune.foundations.displays.PrivateDisplaysModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.google.auto.service.AutoService;
import java.util.Set;

/** The effect of the Life Sight Player Rune (docs/player-runes.md). The Rune is in {@code content.runes}. */
@AutoService(RuneModule.class)
public final class LifeSightModule implements RuneModule {

    /** Updates 5 times a second. */
    private static final int PERIOD_TICKS = 4;

    private LifeSight lifeSight;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ActiveEffectsModule.class, HeartbeatModule.class, PrivateDisplaysModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        lifeSight = new LifeSight(ctx.get(ActiveEffects.class), ctx.get(PrivateDisplays.class));
        ctx.listen(lifeSight);
        ctx.get(Heartbeat.class).every(PERIOD_TICKS, (player, e) -> lifeSight.tick(player));
    }

    @Override
    public void disable() {
        if (lifeSight != null) {
            lifeSight.clearAll();
        }
    }
}
