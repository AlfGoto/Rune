package com.alfgoto.rune.content.jobs;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.jobs.JobsModule;
import com.google.auto.service.AutoService;
import java.util.Set;

/** Registers Fishing (docs/jobs/fishing.md). Account Rate 1.0, like Mining: the player does nothing else then. */
@AutoService(RuneModule.class)
public final class FishingJobModule implements RuneModule {

    public static final Job FISHING = Job.builder("fishing").accountRate(1.0).build();

    @Override
    public void enable(RuneContext ctx) {
        ctx.get(JobRegistry.class).register(FISHING);
    }

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(JobsModule.class);
    }
}
