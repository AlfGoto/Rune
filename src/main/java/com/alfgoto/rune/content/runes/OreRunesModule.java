package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.blocktracking.BlockTrackingModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.TriggersModule;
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
import java.util.concurrent.ThreadLocalRandom;

/** The ore Runes that change blocks: Ore Bloom. (Ore Sense is a visual: see visuals.reveal.OreSenseModule.) */
@AutoService(RuneModule.class)
public final class OreRunesModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                RunesModule.class,
                ActiveEffectsModule.class,
                ItemsModule.class,
                BlockTrackingModule.class,
                CoreRunesModule.class,
                EffectsModule.class,
                TriggersModule.class, BlockBreakerModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneSpec.configured(ctx, "veinminer")
                .rarity(Rarity.LEGENDARY)
                .fits(Set.of(Fit.PICKAXE))
                .ratio()
                .register();
        ctx.listen(new VeinminerListener(
                ctx.get(ItemRegistry.class),
                ctx.get(ActiveEffects.class),
                ctx.get(BlockTracker.class),
                ctx.get(BlockBreaker.class),
                ctx.get(BrokenToolListener.class)::isBroken));
        ctx.listen(new OreBloomListener(
                ctx.get(ItemRegistry.class),
                ctx.get(ActiveEffects.class),
                ctx.get(BlockTracker.class),
                () -> ThreadLocalRandom.current().nextDouble()));
    }
}
