package com.alfgoto.rune.gameplay.bearers;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.Bukkit;

/** The Reward of Rune Bearers. Number: config {@code bearer-reward}. */
@AutoService(RuneModule.class)
public final class BearerRewardModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RuneBearersModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        BearerReward reward = new BearerReward(
                ctx.get(RuneRegistry.class),
                ctx.plugin().getConfig().getInt("bearer-reward.window-seconds"),
                Bukkit::getCurrentTick);
        ctx.listen(new BearerRewardListener(reward));
    }
}
