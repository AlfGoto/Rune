package com.alfgoto.rune.content.jobs;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.jobs.JobsModule;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * Registers Agility (docs/jobs/agility.md). Account Rate 0.5: a player also moves while doing every other Job. Its XP
 * is passive: no action bar line.
 */
@AutoService(RuneModule.class)
public final class AgilityJobModule implements RuneModule {

    public static final Job AGILITY = Job.builder("agility").accountRate(0.5).passiveXp().build();

    @Override
    public void enable(RuneContext ctx) {
        ctx.get(JobRegistry.class).register(AGILITY);
    }

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(JobsModule.class);
    }
}
