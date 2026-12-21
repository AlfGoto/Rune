package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.weapons.SwordArrow;
import com.alfgoto.rune.gameplay.weapons.SwordArrowModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * Sword Arrow (docs/jobs/combat-archery.md): Legendary, no Rank, sword-like, passive. The work is in
 * {@code gameplay.weapons.SwordArrowListener}.
 */
@AutoService(RuneModule.class)
public final class SwordArrowRuneModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, SwordArrowModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneSpec.configured(ctx, SwordArrow.EFFECT)
                .rarity(Rarity.LEGENDARY)
                .fits(Set.of(Fit.SWORD_LIKE))
                .register();
    }
}
