package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.playerrunes.LifeSightModule;
import com.alfgoto.rune.gameplay.playerrunes.PlayerRuneIds;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/** The Life Sight Player Rune: Uncommon, health lines above hostile mobs and players (docs/player-runes.md, D29). */
@AutoService(RuneModule.class)
public final class LifeSightRuneModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, LifeSightModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneSpec.configured(ctx, PlayerRuneIds.LIFE_SIGHT)
                .rarity(Rarity.UNCOMMON)
                .fits(Set.of(Fit.PLAYER))
                .register();
    }
}
