package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.weapons.WitherModule;
import com.alfgoto.rune.gameplay.weapons.Withering;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * Wither (docs/jobs/combat-archery.md, Q9/Q40): Legendary, no Rank, both weapon families. The value is the % of each
 * hit taken again over {@code seconds} (config {@code runes.wither}). The work is in {@code gameplay.weapons.Withering}.
 */
@AutoService(RuneModule.class)
public final class WitherRuneModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, WitherModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneSpec.configured(ctx, Withering.WITHER)
                .rarity(Rarity.LEGENDARY)
                .fits(Set.of(Fit.SWORD_LIKE, Fit.BOW_LIKE))
                .describe("seconds")
                .register();
    }
}
