package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.weapons.Homing;
import com.alfgoto.rune.gameplay.weapons.HomingModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * Homing (docs/jobs/combat-archery.md): Legendary, no Rank, bow-like, passive. The work is in
 * {@code gameplay.weapons.HomingListener}. Numbers: config {@code runes.homing}.
 */
@AutoService(RuneModule.class)
public final class HomingRuneModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, HomingModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneSpec.configured(ctx, Homing.EFFECT)
                .rarity(Rarity.LEGENDARY)
                .fits(Set.of(Fit.BOW_LIKE))
                .register();
    }
}
