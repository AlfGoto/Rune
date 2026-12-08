package com.alfgoto.rune.gameplay.farming;

import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.blocktracking.BlockTrackingModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.ScaleRegistry;
import com.alfgoto.rune.gameplay.jobs.JobsModule;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.google.auto.service.AutoService;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Bounty, the Farming armor mechanic (docs/jobs/farming.md): charges from distinct crop types harvested, the
 * {@code bounty} Scale and the armor effects. Numbers come from {@code armor.bounty} in config.yml.
 */
@AutoService(RuneModule.class)
public final class BountyModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(JobsModule.class, RunesModule.class, EffectsModule.class, BlockTrackingModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ToolLoadout loadout = ctx.get(ToolLoadout.class);
        BountyConfig config = BountyConfig.load(ctx.plugin().getConfig(), ctx.plugin().getLogger());
        Bounty bounty = ctx.provide(
                Bounty.class, new Bounty(config.maxCharges(), config.resetSeconds() * 1000L, System::currentTimeMillis));
        ctx.provide(BountyConfig.class, config);
        ctx.get(ScaleRegistry.class).register(new BountyScale(bounty));
        ctx.listen(new BountyListener(ctx.plugin(), bounty, loadout, config.resetSeconds()));
        ctx.listen(new BountyArmorListener(
                ctx.plugin(), loadout, ctx.get(BlockTracker.class), () -> ThreadLocalRandom.current().nextDouble()));
    }
}
