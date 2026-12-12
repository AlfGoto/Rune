package com.alfgoto.rune.gameplay.jobs;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.Triggers;
import com.alfgoto.rune.foundations.triggers.TriggersModule;
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import com.alfgoto.rune.gameplay.veins.BlockBreakerModule;
import com.google.auto.service.AutoService;
import java.util.Set;

/** Cane, cactus, bamboo and kelp: the blocks that fall when one is broken give XP too. */
@AutoService(RuneModule.class)
public final class CascadeBreakModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(TriggersModule.class, JobsModule.class, BlockBreakerModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ctx.listen(new CascadeBreakListener(ctx.get(BlockBreaker.class)));
    }
}
