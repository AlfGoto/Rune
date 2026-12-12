package com.alfgoto.rune.foundations.blocktracking;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.Triggers;
import com.alfgoto.rune.foundations.triggers.TriggersModule;
import com.alfgoto.rune.text.Text;
import com.google.auto.service.AutoService;
import java.util.Set;

/** Wires Block Tracking: the tracker service, its listener and {@code /rune debug blocks}. */
@AutoService(RuneModule.class)
public final class BlockTrackingModule implements RuneModule {

    private PdcBlockTracker pdcTracker;

    @Override
    public void enable(RuneContext ctx) {
        pdcTracker = new PdcBlockTracker(Text.NAMESPACE);
        BlockTracker tracker = ctx.provide(BlockTracker.class, pdcTracker);
        ctx.get(Triggers.class).useTags(tracker::tags);
        ctx.listen(new BlockCacheListener(pdcTracker));
        ctx.listen(new BlockTrackingListener(tracker));
        SaplingPlanters planters = ctx.provide(SaplingPlanters.class, new SaplingPlanters(Text.NAMESPACE));
        ctx.listen(new SaplingPlanterListener(planters));
        ctx.debug(new BlocksDebug(tracker));
    }

    /** Plugin stop: write every changed chunk back to the chunk data. */
    @Override
    public void disable() {
        if (pdcTracker != null) {
            pdcTracker.flush();
        }
    }

    /**
     * Triggers must be enabled first: its break listener and ours both run at MONITOR, and Job XP reads a block's
     * tags from the Rune break event before this module clears them.
     */
    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(TriggersModule.class);
    }
}
