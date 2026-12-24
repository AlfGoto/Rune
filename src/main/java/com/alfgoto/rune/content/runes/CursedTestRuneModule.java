package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.RankValues;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * The hidden test Cursed Rune: no effect, 2 Ranks, fits the player. The Cursed Cache gives it only while no real
 * Cursed Rune exists.
 */
@AutoService(RuneModule.class)
public final class CursedTestRuneModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneSpec.configured(ctx, "test_cursed")
                .values(RankValues.of(1, 1, 2))
                .rarity(Rarity.CURSED)
                .fits(Set.of(Fit.PLAYER))
                .register();
    }
}
