package com.alfgoto.rune.gameplay.fishing;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemReward;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.rewards.Drop;
import com.alfgoto.rune.gameplay.rewards.Reward;
import com.alfgoto.rune.gameplay.rewards.RollContext;
import java.util.random.RandomGenerator;
import org.bukkit.Bukkit;

/** A Relic that is fished up: only a player at {@code minLevel} or more in {@code job} can catch it. */
public record FishedRelic(String itemId, Job job, int minLevel, JobProgress progress, ItemRegistry items)
        implements Reward {

    @Override
    public boolean available(RollContext context) {
        // A Job Level can only be read for an online player: a catch always has one.
        return Bukkit.getPlayer(context.player()) != null
                && progress.jobLevel(context.player(), job) >= minLevel
                && item().available(context);
    }

    @Override
    public Drop roll(RollContext context, RandomGenerator random) {
        return item().roll(context, random);
    }

    private ItemReward item() {
        return new ItemReward(items, itemId, 1, 1);
    }
}
