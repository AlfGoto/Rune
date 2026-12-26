package com.alfgoto.rune.gameplay.drops;

import com.alfgoto.rune.foundations.blocktracking.BlockTrackingModule;
import com.alfgoto.rune.foundations.customblocks.CustomBlocks;
import com.alfgoto.rune.foundations.customblocks.CustomBlocksModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.Triggers;
import com.alfgoto.rune.gameplay.drops.DropPipeline.Stage;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.google.auto.service.AutoService;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleSupplier;

/** Drop-changing Runes (Fortune, Smelt, Silk Touch): changes the drops of blocks broken with a Rune Tool. */
@AutoService(RuneModule.class)
public final class DropsModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, RunesModule.class, ActiveEffectsModule.class, BlockTrackingModule.class,
                CustomBlocksModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        CustomBlocks customBlocks = ctx.get(CustomBlocks.class);
        ItemRegistry items = ctx.get(ItemRegistry.class);
        ActiveEffects active = ctx.get(ActiveEffects.class);
        DoubleSupplier random = () -> ThreadLocalRandom.current().nextDouble();
        // The one listener of the drop effects: other modules add steps to the stages (Replace, Multiply, Route).
        DropPipeline pipeline = ctx.provide(DropPipeline.class, new DropPipeline(ctx.get(Triggers.class)));
        ctx.listen(pipeline);
        ctx.listen(new DropOwner());
        // Replace: Fortune and Smelt (Silk Touch is a BlockBreakEvent listener, not a drop step).
        DropEffectsListener effects = new DropEffectsListener(
                items, active, new Smelting(), random, block -> customBlocks.at(block).isPresent());
        ctx.listen(effects);
        pipeline.register(Stage.REPLACE, effects);
        // Multiply
        pipeline.register(Stage.MULTIPLY, new BonusGemsListener(items, active, random));
        pipeline.register(Stage.MULTIPLY, new TripleOresListener(items, active, random));
        pipeline.register(Stage.MULTIPLY, new TripleLogsListener(items, active, random));
        pipeline.register(Stage.MULTIPLY, new BountifulGourdsListener(items, active, random));
        pipeline.register(Stage.MULTIPLY, new DoubleHarvestListener(items, active, random));
        // Route: Ender and Magnet. Ore Pull and Sandworm use pipeline.withInventoryRoute.
        pipeline.register(
                Stage.ROUTE,
                new MagnetListener(items, active, task -> ctx.plugin().getServer().getScheduler()
                        .runTask(ctx.plugin(), task)));
    }
}
