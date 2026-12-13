package com.alfgoto.rune.gameplay.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.google.auto.service.AutoService;
import java.util.Set;

/** The {@link HiddenEnchantments} service (D46). */
@AutoService(RuneModule.class)
public final class HiddenEnchantmentsModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ActiveEffectsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ctx.listen(ctx.provide(HiddenEnchantments.class, new HiddenEnchantments(ctx.get(ActiveEffects.class))));
    }
}
