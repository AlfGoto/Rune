package com.alfgoto.rune.content.jobs;

import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;

/** Job definitions decided in docs/design-decisions.md. Account Rates: Mining 1.0, Woodcutting 0.8, Excavation 0.7, Farming 1.0. */
public final class CoreJobs {

    public static final Job MINING = Job.builder("mining").accountRate(1.0).build();
    public static final Job WOODCUTTING = Job.builder("woodcutting").accountRate(0.8).build();
    public static final Job EXCAVATION = Job.builder("excavation").accountRate(0.7).build();

    public static final Job FARMING = Job.builder("farming").accountRate(1.0).build();

    private CoreJobs() {}

    /** Adds every core Job to the shared registry. */
    public static void registerAll(JobRegistry jobs) {
        jobs.register(MINING);
        jobs.register(WOODCUTTING);
        jobs.register(EXCAVATION);
        jobs.register(FARMING);
    }
}
