package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.content.jobs.FishingJobModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * The Lava Fishing Rune (docs/jobs/fishing/lava-fishing.md): the rod can also fish in lava. On or off, so Max Rank 1.
 * {@code gameplay.fishing} reads the effect.
 */
@AutoService(RuneModule.class)
public final class LavaFishingRuneModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, FishingJobModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneSpec.configured(ctx, "lava_fishing")
                .rarity(Rarity.EPIC)
                .fits(Set.of(Fit.FISHING_ROD))
                .job(FishingJobModule.FISHING)
                .valueIsRank(1)
                .register();
    }
}
