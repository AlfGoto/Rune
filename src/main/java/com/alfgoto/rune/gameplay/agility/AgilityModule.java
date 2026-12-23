package com.alfgoto.rune.gameplay.agility;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.jobs.JobsModule;
import com.alfgoto.rune.gameplay.playerrunes.PlayerRunesModule;
import com.alfgoto.rune.gameplay.playerrunes.WallHolds;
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

    /** Below this the multiplier is 0 (floating point leftovers of the fade). */
    private static final double MIN_MULTIPLIER = 1e-6;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(JobsModule.class, HeartbeatModule.class, PlayerRunesModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        MovementSettings settings = MovementSettings.read(ctx.plugin().getConfig());
        JobRegistry jobs = ctx.get(JobRegistry.class);
        JobProgress progress = ctx.get(JobProgress.class);
        MovementTracker tracker = new MovementTracker(settings);
        SmallArea area = new SmallArea(SmallArea.Settings.read(ctx.plugin().getConfig()));
        ctx.listen(new MovementListener(tracker));
        WallHolds walls = ctx.get(WallHolds.class);
        ctx.get(Heartbeat.class).every(settings.checkTicks(), (player, effects) -> {
            // Read on every beat: standing still counts as staying in the area.
            double multiplier =
                    area.multiplier(player.getUniqueId(), player.getLocation(), System.currentTimeMillis());
            tracker.beat(player.getUniqueId(), MovementSample.of(player, walls.holding(player)))
                    .ifPresent(moved -> reward(jobs, progress, settings, player, moved, multiplier));
        });
    }

    /**
     * Gives the XP of a group of blocks and fires its Job Action. {@code multiplier} comes from {@link SmallArea}: at
     * 0 nothing happens.
     */
    static void reward(
            JobRegistry jobs,
            JobProgress progress,
            MovementSettings settings,
            Player player,
            MovementTracker.Moved moved,
            double multiplier) {
        if (multiplier < MIN_MULTIPLIER) {
            return;
        }
        jobs.registry().find(JOB).ifPresent(job -> {
            double xp = moved.blocks() * settings.xpPerBlock() * multiplier;
            progress.addJobXp(player.getUniqueId(), job, xp);
            Bukkit.getPluginManager()
                    .callEvent(JobActionEvent.movement(
                            player,
                            job,
                            xp,
                            player.getLocation(),
                            moved.mode(),
                            moved.blocks(),
                            multiplier >= 1));
        });
    }
}
