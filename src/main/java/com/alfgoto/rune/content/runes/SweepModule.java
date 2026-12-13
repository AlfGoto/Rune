package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.TriggersModule;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.farming.AreaHarvest;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import com.alfgoto.rune.gameplay.veins.BlockBreakerModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/** Sweep / Fauchage: Epic, hoe only, Rank 1-4 harvests a 2×2, 3×3, 4×4, 5×5 square. Done by {@link SweepListener}. */
@AutoService(RuneModule.class)
public final class SweepModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, ActiveEffectsModule.class, ItemsModule.class, EffectsModule.class, TriggersModule.class, BlockBreakerModule.class);
    }

    /** The Effect value is the Rank itself (1 to 4); the square side is Rank + 1. */
    @Override
    public void enable(RuneContext ctx) {
        RuneSpec.configured(ctx, "sweep")
                .effectId(SweepListener.EFFECT_ID)
                .valueIsRank(4)
                .maxRankOptional()
                .rarity(Rarity.EPIC)
                .fits(Set.of(Fit.HOE))
                .describe("size", SweepListener::size)
                .register();
        ctx.listen(new SweepListener(
                ctx.get(ItemRegistry.class),
                ctx.get(ActiveEffects.class),
                new AreaHarvest(ctx.get(BlockBreaker.class)),
                ctx.get(BrokenToolListener.class)::isBroken));
    }
}
