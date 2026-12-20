package com.alfgoto.rune.content.jobs;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.jobs.JobsModule;
import com.google.auto.service.AutoService;
import java.util.Set;

/** Registers Combat and Archery (docs/jobs/combat-archery.md). Account Rate 1.0 for both. */
@AutoService(RuneModule.class)
public final class CombatJobsModule implements RuneModule {

    public static final Job COMBAT = Job.builder("combat").accountRate(1.0).build();
    public static final Job ARCHERY = Job.builder("archery").accountRate(1.0).build();

    @Override
    public void enable(RuneContext ctx) {
        JobRegistry jobs = ctx.get(JobRegistry.class);
        jobs.register(COMBAT);
        jobs.register(ARCHERY);
    }

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(JobsModule.class);
    }
}
