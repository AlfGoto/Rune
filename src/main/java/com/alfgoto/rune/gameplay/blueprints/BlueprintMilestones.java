package com.alfgoto.rune.gameplay.blueprints;

import com.alfgoto.rune.foundations.config.BlueprintConfig;
import com.alfgoto.rune.gameplay.items.GiveSubcommand;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobLevelListener;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

/**
 * Gives the Milestone Blueprints (config {@code blueprints.milestones}) when a Job Level goes up. A Blueprint the
 * player already used is not given again; one that is not registered yet is skipped.
 *
 * <p>Backfill: on join, a player already past a milestone level gets that Blueprint once, only for the ids in
 * {@code backfillIds} (Blueprints that were not live before). A stored flag per Blueprint makes sure it never runs
 * twice, and a Blueprint already used is not given.
 */
final class BlueprintMilestones implements JobLevelListener, Listener {

    private final Blueprints blueprints;
    private final BlueprintConfig config;
    private final JobProgress progress;
    private final JobRegistry jobs;
    private final Set<String> backfillIds;

    BlueprintMilestones(
            Blueprints blueprints,
            BlueprintConfig config,
            JobProgress progress,
            JobRegistry jobs,
            Set<String> backfillIds) {
        this.blueprints = blueprints;
        this.config = config;
        this.progress = progress;
        this.jobs = jobs;
        this.backfillIds = Set.copyOf(backfillIds);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        for (BlueprintConfig.Milestone milestone : config.milestones()) {
            if (!backfillIds.contains(milestone.blueprint())) {
                continue; // live before the backfill: players already got it by level-up
            }
            Job job = jobs.registry().find(milestone.job()).orElse(null);
            Blueprint blueprint = blueprints.find(milestone.blueprint()).orElse(null);
            if (job == null || blueprint == null || blueprints.isBackfilled(uuid, blueprint.id())) {
                continue;
            }
            if (progress.jobLevel(uuid, job) < milestone.level()) {
                continue; // the level-up gives it later
            }
            blueprints.markBackfilled(uuid, blueprint.id());
            if (!blueprints.isUnlocked(uuid, blueprint.id())) {
                award(player, milestone, blueprint);
            }
        }
    }

    @Override
    public void onJobLevelChange(UUID uuid, Job job, int levelBefore, int levelAfter) {
        Player player = Bukkit.getPlayer(uuid);
        if (player == null) {
            return;
        }
        for (BlueprintConfig.Milestone milestone : config.milestones()) {
            if (!milestone.job().equals(job.id())
                    || milestone.level() <= levelBefore
                    || milestone.level() > levelAfter) {
                continue;
            }
            Blueprint blueprint = blueprints.find(milestone.blueprint()).orElse(null);
            if (blueprint == null || blueprints.isUnlocked(uuid, blueprint.id())) {
                continue;
            }
            blueprints.markBackfilled(uuid, blueprint.id());
            award(player, milestone, blueprint);
        }
    }

    private void award(Player player, BlueprintConfig.Milestone milestone, Blueprint blueprint) {
        GiveSubcommand.give(player, blueprints.create(blueprint));
        player.sendMessage(Component.translatable(
                        "rune.blueprint.milestone",
                        "Level %s reached: Blueprint earned: %s.",
                        Component.text(milestone.level()),
                        Component.translatable(blueprint.translationKey(), blueprint.fallbackName()))
                .color(NamedTextColor.GOLD));
    }
}
