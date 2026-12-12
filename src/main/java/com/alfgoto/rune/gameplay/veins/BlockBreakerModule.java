package com.alfgoto.rune.gameplay.veins;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.Triggers;
import com.alfgoto.rune.foundations.triggers.TriggersModule;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.google.auto.service.AutoService;
import java.util.Set;

/** Provides the one {@link BlockBreaker} every multi-block effect breaks through. */
@AutoService(RuneModule.class)
public final class BlockBreakerModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(TriggersModule.class, ItemsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ctx.listen(ctx.provide(
                BlockBreaker.class,
                new BlockBreaker(
                        ctx.get(Triggers.class),
                        ctx.get(ItemRegistry.class),
                        ctx.get(BrokenToolListener.class)::isBroken)));
    }
}
