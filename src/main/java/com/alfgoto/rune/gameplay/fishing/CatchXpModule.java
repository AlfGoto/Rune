package com.alfgoto.rune.gameplay.fishing;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.blueprints.Blueprints;
import com.alfgoto.rune.gameplay.blueprints.BlueprintsModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.jobs.JobsModule;
import com.google.auto.service.AutoService;
import java.util.Set;

/** Job XP for catches (Fishing). Config: {@code fishing.xp}, {@code fishing.junk-items}, {@code fishing.junk-ids}. */
@AutoService(RuneModule.class)
public final class CatchXpModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(FishingSpotsModule.class, JobsModule.class, ItemsModule.class, BlueprintsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ItemRegistry items = ctx.get(ItemRegistry.class);
        Blueprints blueprints = ctx.get(Blueprints.class);
        ctx.listen(ctx.provide(
                CatchXpListener.class,
                new CatchXpListener(
                        ctx.get(FishingSpots.class),
                        CatchSettings.load(ctx.plugin().getConfig()),
                        items::of,
                        stack -> blueprints.idOf(stack).map(blueprints::rarityOf),
                        ctx.get(JobRegistry.class),
                        ctx.get(JobProgress.class),
                        CatchXpListener.familyKey(ctx.plugin()))));
    }
}
