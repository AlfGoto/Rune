package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.content.jobs.FishingJobModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.fishing.FishingStatsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * Lure and Luck of the Sea (docs/jobs/fishing.md, "Runes"): the rod Runes that copy the vanilla enchantments.
 * {@link FishingStatsModule} reads their effects.
 */
@AutoService(RuneModule.class)
public final class LureAndLuckModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, FishingStatsModule.class, FishingJobModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneSpec.configured(ctx, "lure")
                .effectId(FishingStatsModule.BITE_SPEED)
                .rarity(Rarity.COMMON)
                .fits(Set.of(Fit.FISHING_ROD))
                .job(FishingJobModule.FISHING)
                .register();
        RuneSpec.configured(ctx, "luck_of_the_sea")
                .effectId(FishingStatsModule.LUCK)
                .rarity(Rarity.RARE)
                .fits(Set.of(Fit.FISHING_ROD))
                .job(FishingJobModule.FISHING)
                .register();
    }
}
