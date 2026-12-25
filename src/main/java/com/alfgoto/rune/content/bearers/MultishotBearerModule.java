package com.alfgoto.rune.content.bearers;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.bearers.RuneBearers;
import com.alfgoto.rune.gameplay.bearers.RuneBearersModule;
import com.google.auto.service.AutoService;
import java.util.Set;

/** Multishot for Rune Bearers. Numbers: config {@code multishot-bearer}. */
@AutoService(RuneModule.class)
public final class MultishotBearerModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RuneBearersModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        double step = ctx.plugin().getConfig().getDouble("multishot-bearer.step-degrees");
        ctx.get(RuneBearers.class).add(new MultishotBearer());
        ctx.plugin().getServer().getPluginManager().registerEvents(new MultishotBearerListener(step), ctx.plugin());
    }
}
