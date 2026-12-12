package com.alfgoto.rune.gameplay.durability;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.excavation.SkyRepair;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.google.auto.service.AutoService;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/** Durability Runes (Unbreaking): less durability use on Rune Tools. */
@AutoService(RuneModule.class)
public final class DurabilityModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, RunesModule.class, ActiveEffectsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ctx.listen(new UnbreakingListener(
                ctx.get(ItemRegistry.class),
                ctx.get(ToolLoadout.class),
                () -> ThreadLocalRandom.current().nextDouble()));
        ctx.plugin().getServer().getScheduler().runTaskTimer(
                ctx.plugin(),
                new DarknessRepair(ctx.plugin(), ctx.get(ItemRegistry.class), ctx.get(ToolLoadout.class)),
                DarknessRepair.PERIOD_TICKS,
                DarknessRepair.PERIOD_TICKS);
        ctx.plugin().getServer().getScheduler().runTaskTimer(
                ctx.plugin(),
                new SkyRepair(ctx.plugin(), ctx.get(ItemRegistry.class), ctx.get(ActiveEffects.class),
                        ctx.get(BrokenToolListener.class)::isBroken),
                SkyRepair.PERIOD_TICKS,
                SkyRepair.PERIOD_TICKS);
    }
}
