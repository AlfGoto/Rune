package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.finds.TroveModule;
import com.google.auto.service.AutoService;
import java.util.Set;

/** Registers the Trove action bar feedback. */
@AutoService(RuneModule.class)
public final class TroveFeedbackModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(TroveModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ctx.listen(new TroveFeedback());
    }
}
