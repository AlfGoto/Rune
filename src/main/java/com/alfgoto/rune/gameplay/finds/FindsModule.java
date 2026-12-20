package com.alfgoto.rune.gameplay.finds;

import com.alfgoto.rune.foundations.blocktracking.BlockTrackingModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.triggers.Triggers;
import com.alfgoto.rune.foundations.triggers.TriggersModule;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.jobs.JobsModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.playerrunes.PlayerRunesModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.google.auto.service.AutoService;
import java.util.Set;

/** The one Find engine (docs/jobs/excavation.md, docs/history/rework-1.1.md D10 to D13). Content modules add the Finds to the {@link FindRegistry}. */
@AutoService(RuneModule.class)
public final class FindsModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class,
                RunesModule.class,
                PlayerRunesModule.class,
                ActiveEffectsModule.class,
                TriggersModule.class,
                JobsModule.class,
                BlockTrackingModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        FindRegistry registry = ctx.provide(FindRegistry.class, new FindRegistry());
        ItemRegistry items = ctx.get(ItemRegistry.class);
        FindChance chance = new FindChance(ctx.get(ActiveEffects.class));
        FindSettings settings = FindSettings.from(ctx.plugin().getConfig().getConfigurationSection("finds"));
        FindEngine engine = ctx.provide(FindEngine.class, new FindEngine(
                registry,
                items,
                chance,
                ctx.get(BlockTracker.class),
                ctx.get(JobProgress.class),
                settings,
                ctx.plugin().getServer().getPluginManager()));
        ctx.listen(new FindDropListener(engine, ctx.get(Triggers.class)::snapshot));
    }
}
