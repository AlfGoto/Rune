package com.alfgoto.rune.gameplay.agility;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.jobs.JobsModule;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/** Job XP for moving (Agility): reads where players are on a {@link Heartbeat} beat. Config: {@code agility}. */
@AutoService(RuneModule.class)
public final class AgilityModule implements RuneModule {

    private static final String JOB = "agility";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(JobsModule.class, HeartbeatModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        MovementSettings settings = MovementSettings.read(ctx.plugin().getConfig());
        JobRegistry jobs = ctx.get(JobRegistry.class);
        JobProgress progress = ctx.get(JobProgress.class);
        MovementTracker tracker = new MovementTracker(settings);
        ctx.listen(new MovementListener(tracker));
        ctx.get(Heartbeat.class).every(settings.checkTicks(), (player, effects) -> tracker
                .beat(player.getUniqueId(), MovementSample.of(player))
                .ifPresent(moved -> reward(jobs, progress, settings, player, moved)));
    }

    /** Gives the XP of a group of blocks and fires its Job Action. */
    static void reward(
            JobRegistry jobs,
            JobProgress progress,
            MovementSettings settings,
            Player player,
            MovementTracker.Moved moved) {
        jobs.registry().find(JOB).ifPresent(job -> {
            double xp = moved.blocks() * settings.xpPerBlock();
            progress.addJobXp(player.getUniqueId(), job, xp);
            Bukkit.getPluginManager()
                    .callEvent(JobActionEvent.movement(
                            player, job, xp, player.getLocation(), moved.mode(), moved.blocks()));
        });
    }
}
