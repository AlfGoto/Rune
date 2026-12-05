package com.alfgoto.rune.foundations.customblocks;

import com.alfgoto.rune.foundations.blocktracking.BlockTrackingModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.TriggersModule;
import com.alfgoto.rune.text.Text;
import com.google.auto.service.AutoService;
import java.util.Set;

/** Custom Blocks (ADR 0006): the {@link CustomBlocks} service (empty; content fills it) and its guard listener. */
@AutoService(RuneModule.class)
public final class CustomBlocksModule implements RuneModule {

    @Override
    public void enable(RuneContext ctx) {
        CustomBlocks blocks = ctx.provide(CustomBlocks.class, new CustomBlocks(Text.NAMESPACE));
        ctx.listen(new CustomBlockListener(blocks));
    }

    /** The crop tag is cleared at MONITOR on break: Triggers must fire the Rune break event before that. */
    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(TriggersModule.class, BlockTrackingModule.class);
    }
}
