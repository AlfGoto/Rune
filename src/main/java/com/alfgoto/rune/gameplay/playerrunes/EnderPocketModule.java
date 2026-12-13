package com.alfgoto.rune.gameplay.playerrunes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.LoadoutGuards;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.storage.PlayerStorage;
import com.google.auto.service.AutoService;
import java.util.Set;

/** The effect of the Ender Pocket Player Rune (docs/player-runes.md). The Rune is in {@code content.runes}. */
@AutoService(RuneModule.class)
public final class EnderPocketModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ActiveEffectsModule.class, RunesModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        double base = ctx.config().runeNumber(PlayerRuneIds.ENDER_POCKET, "base").orElse(1);
        double perRank = ctx.config().runeNumber(PlayerRuneIds.ENDER_POCKET, "per-rank").orElse(1);
        EnderPocket pocket = new EnderPocket(
                ctx.plugin(),
                ctx.get(ActiveEffects.class),
                ctx.get(PlayerStorage.class),
                rank -> rank <= 0 ? 0 : (int) (base + perRank * (rank - 1)));
        ctx.listen(pocket);
        ctx.get(LoadoutGuards.class).register(pocket::guard);
    }
}
