package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.weapons.Burning;
import com.alfgoto.rune.gameplay.weapons.BurningModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * Fire Aspect (docs/jobs/combat-archery.md): Uncommon, no Max Rank, both weapon families. The value is the fire damage
 * per second (1 per Rank). The work is in {@code gameplay.weapons.Burning}. Numbers: config {@code runes.fire_aspect}.
 */
@AutoService(RuneModule.class)
public final class FireAspectRuneModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, BurningModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneSpec.configured(ctx, Burning.FIRE_ASPECT)
                .maxRankOptional()
                .rarity(Rarity.UNCOMMON)
                .fits(Set.of(Fit.SWORD_LIKE, Fit.BOW_LIKE))
                .describe("seconds")
                .register();
    }
}
