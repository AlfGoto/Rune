package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * The Light Step armor Rune (D27): Epic, boots, Max Rank 1, fixed Capacity Cost 1. Done by
 * {@link LightStepListener}.
 */
@AutoService(RuneModule.class)
public final class LightStepModule implements RuneModule {

    public static final String ID = "light_step";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, ActiveEffectsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var registered = RuneSpec.configured(ctx, ID)
                .rarity(Rarity.EPIC)
                .fits(Set.of(Fit.BOOTS))
                .capacityCost(1)
                .register();
        if (registered.isEmpty()) {
            return;
        }
        ctx.listen(new LightStepListener(ctx.get(ActiveEffects.class)));
    }
}
