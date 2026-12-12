package com.alfgoto.rune.gameplay.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.google.auto.service.AutoService;
import java.util.Set;

/** The {@link ActiveEffects} service: what Runes and Traits are active on each player. */
@AutoService(RuneModule.class)
public final class ActiveEffectsModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ActiveEffects effects = ctx.provide(
                ActiveEffects.class,
                new ActiveEffects(
                        ctx.plugin(),
                        ctx.get(PlayerLoadout.class),
                        ctx.get(ToolLoadout.class),
                        ctx.get(BrokenToolListener.class)::isBroken));
        ctx.listen(effects);
    }
}
