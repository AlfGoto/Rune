package com.alfgoto.rune.gameplay.playerrunes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.storage.PlayerStorage;
import com.google.auto.service.AutoService;
import java.util.Set;

/** The effect of the Ender Pocket Player Rune (docs/player-runes.md). The Rune is in {@code content.runes}. */
@AutoService(RuneModule.class)
public final class EnderPocketModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ActiveEffectsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ctx.listen(new EnderPocket(ctx.plugin(), ctx.get(ActiveEffects.class), ctx.get(PlayerStorage.class)));
    }
}
