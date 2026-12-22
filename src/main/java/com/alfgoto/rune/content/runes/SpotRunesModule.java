package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.content.jobs.FishingJobModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.fishing.FishingSpots;
import com.alfgoto.rune.gameplay.fishing.FishingSpotsModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.entity.Player;

/**
 * The Fishing Spot Runes (docs/jobs/fishing.md, "Runes"): Frequent Spots and Lasting Spots. Both count while the rod
 * is in the main hand. {@link FishingSpots} takes the best value of the players around.
 */
@AutoService(RuneModule.class)
public final class SpotRunesModule implements RuneModule {

    private static final String FREQUENT = "frequent_spots";
    private static final String LASTING = "lasting_spots";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                RunesModule.class,
                EffectsModule.class,
                ActiveEffectsModule.class,
                FishingSpotsModule.class,
                FishingJobModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        for (String id : new String[] {FREQUENT, LASTING}) {
            RuneSpec.configured(ctx, id)
                    .rarity(Rarity.UNCOMMON)
                    .fits(Set.of(Fit.FISHING_ROD))
                    .job(FishingJobModule.FISHING)
                    .register();
        }
        FishingSpots spots = ctx.get(FishingSpots.class);
        ActiveEffects effects = ctx.get(ActiveEffects.class);
        spots.addExtraSpots(player -> held(effects, player, FREQUENT));
        spots.addDurationBonus(player -> held(effects, player, LASTING) / 100);
    }

    /** The value of this Rune on the held rod: a number of spots (Frequent) or a % (Lasting). */
    private static double held(ActiveEffects effects, Player player, String id) {
        return Stacking.total(id, effects.tool(player));
    }
}
