package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.runes.Echoes;
import com.alfgoto.rune.gameplay.runes.EchoesModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * The Echo Player Rune: Legendary, every active effect (Active Rune, Trait click) fires a second time. The
 * {@link Echoes} service itself comes from {@link EchoesModule} (docs/services/echoes.md, docs/player-runes/echo.md).
 */
@AutoService(RuneModule.class)
public final class EchoModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, EchoesModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneSpec.configured(ctx, Echoes.ID)
                .rarity(Rarity.LEGENDARY)
                .fits(Set.of(Fit.PLAYER))
                .require("delay-seconds")
                .register();
    }
}
