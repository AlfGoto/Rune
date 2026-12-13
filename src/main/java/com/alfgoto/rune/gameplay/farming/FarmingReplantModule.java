package com.alfgoto.rune.gameplay.farming;

import com.alfgoto.rune.foundations.customblocks.CustomBlocks;
import com.alfgoto.rune.foundations.customblocks.CustomBlocksModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.google.auto.service.AutoService;
import java.util.Set;

/** Replant on hoes: a harvested mature crop is replanted for free (docs/jobs/farming.md). */
@AutoService(RuneModule.class)
public final class FarmingReplantModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, RunesModule.class, ActiveEffectsModule.class, EffectsModule.class, CustomBlocksModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ctx.listen(new CropReplantListener(ctx.plugin(), ctx.get(ItemRegistry.class), ctx.get(ActiveEffects.class),
                ctx.get(CustomBlocks.class)));
    }
}
