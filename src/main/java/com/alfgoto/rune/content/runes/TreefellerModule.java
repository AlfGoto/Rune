package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.blocktracking.BlockTrackingModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.trees.TreeScan;
import com.alfgoto.rune.foundations.trees.TreesModule;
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

/** Treefeller: Epic, axe only. The felling is done by {@link TreefellerListener}. */
@AutoService(RuneModule.class)
public final class TreefellerModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                RunesModule.class,
                ActiveEffectsModule.class,
                ItemsModule.class,
                BlockTrackingModule.class,
                EffectsModule.class,
                TriggersModule.class,
                BlockBreakerModule.class,
                TreesModule.class);
    }

    /**
     * The value is the block cap: base (16) times ratio (2) each Rank, so 16 / 32 / 64, all from config
     * ({@code runes.treefeller}).
     */
    @Override
    public void enable(RuneContext ctx) {
        RuneSpec.configured(ctx, "treefeller")
                .effectId(TreefellerListener.EFFECT_ID)
                .ratio()
                .rarity(Rarity.EPIC)
                .fits(Set.of(Fit.AXE))
                .register();
        ctx.listen(new TreefellerListener(
                ctx.get(ItemRegistry.class),
                ctx.get(ActiveEffects.class),
                ctx.get(BlockTracker.class),
                ctx.get(TreeScan.class),
                ctx.get(BlockBreaker.class),
                ctx.get(BrokenToolListener.class)::isBroken));
    }
}
