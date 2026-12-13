package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.finds.FindChance;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * Prospector (docs/jobs/excavation.md): Uncommon, shovel. It binds the {@code find_chance} Effect
 * ({@link FindChance#ID}): +15% Find chance per Rank, stacked with the Prospector's Shovel Trait. the Find engine reads
 * the stacked percent, so the Effect itself does nothing. Numbers: config {@code runes.prospector}.
 */
@AutoService(RuneModule.class)
public final class ProspectorRuneModule implements RuneModule {

    static final String ID = "prospector";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        // The id is the shared find_chance id: FindChance adds up every source with it (Stacking).
        RuneSpec.configured(ctx, ID)
                .effectId(FindChance.ID)
                .rarity(Rarity.UNCOMMON)
                .fits(Set.of(Fit.SHOVEL))
                .register();
    }
}
