package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.content.jobs.CoreJobs;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.TriggersModule;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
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

/** Tunnel / Galerie: Epic, shovel only, Rank 1-3 digs 1×2, 2×2, 3×3. The digging is done by {@link TunnelListener}. */
@AutoService(RuneModule.class)
public final class TunnelModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, ActiveEffectsModule.class, ItemsModule.class, EffectsModule.class, TriggersModule.class, BlockBreakerModule.class);
    }

    /** The Effect value is the Rank itself (1, 2, 3); the shape comes from {@link TunnelShape}. */
    @Override
    public void enable(RuneContext ctx) {
        RuneSpec.configured(ctx, "tunnel")
                .effectId(TunnelListener.EFFECT_ID)
                .valueIsRank(3)
                .maxRankOptional()
                .rarity(Rarity.EPIC)
                .fits(Set.of(Fit.SHOVEL))
                .job(CoreJobs.EXCAVATION)
                .describe("width", TunnelShape::width)
                .describe("height", TunnelShape::height)
                .register();
        ctx.listen(new TunnelListener(
                ctx.get(ItemRegistry.class),
                ctx.get(ActiveEffects.class),
                ctx.get(BlockBreaker.class),
                ctx.get(BrokenToolListener.class)::isBroken));
    }
}
