package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.finds.FindsModule;
import com.google.auto.service.AutoService;
import java.util.Set;

/** Wires the sound and the particle of a Find that dropped. */
@AutoService(RuneModule.class)
public final class FindFeedbackModule implements RuneModule {

    @Override
    public void enable(RuneContext ctx) {
        ctx.listen(new FindFeedback());
    }

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(FindsModule.class);
    }
}
