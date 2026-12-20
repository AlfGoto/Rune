package com.alfgoto.rune.visuals.transmutation;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.visuals.menu.MenuModule;
import com.google.auto.service.AutoService;
import java.util.Set;
import java.util.random.RandomGenerator;

/** The Transmutation menu at the enchanting table (D22, D23). */
@AutoService(RuneModule.class)
public final class TransmutationModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, MenuModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ctx.listen(new TransmutationListener(ctx.get(RuneRegistry.class), RandomGenerator.getDefault()));
    }
}
