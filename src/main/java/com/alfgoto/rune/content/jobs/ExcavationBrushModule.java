package com.alfgoto.rune.content.jobs;

import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.excavation.BrushXpListener;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.google.auto.service.AutoService;
import java.util.Set;

/** Excavation XP for brushing a natural suspicious sand or gravel block (config key jobs.brush-xp). */
@AutoService(RuneModule.class)
public final class ExcavationBrushModule implements RuneModule {

    private static final double DEFAULT_XP = 25;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(CoreJobsModule.class, HeartbeatModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        double xp = ctx.plugin().getConfig().getDouble("jobs.brush-xp", DEFAULT_XP);
        if (xp <= 0) {
            return;
        }
        BrushXpListener listener = new BrushXpListener(
                ctx.plugin(),
                ctx.get(BlockTracker.class),
                ctx.get(JobProgress.class),
                ctx.get(JobRegistry.class).registry().get("excavation"),
                xp);
        ctx.listen(listener);
        listener.start(ctx.get(Heartbeat.class));
    }
}
