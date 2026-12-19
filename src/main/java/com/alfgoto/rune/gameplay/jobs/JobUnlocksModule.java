package com.alfgoto.rune.gameplay.jobs;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.blueprints.Blueprints;
import com.alfgoto.rune.gameplay.blueprints.BlueprintsModule;
import com.alfgoto.rune.gameplay.caches.CacheDrops;
import com.alfgoto.rune.gameplay.caches.CachesModule;
import com.alfgoto.rune.gameplay.crafting.CraftingModule;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * Provides {@link JobUnlockSource}: the one place that wires {@code JobUnlocks.build}, so the Unlock Tree and the
 * Codex Job page never drift. The registries are read lazily, when a list is asked for (ADR 0004).
 */
@AutoService(RuneModule.class)
public final class JobUnlocksModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                JobsModule.class,
                CraftingModule.class,
                BlueprintsModule.class,
                CachesModule.class,
                ItemsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RecipeBook recipes = ctx.get(RecipeBook.class);
        Blueprints blueprints = ctx.get(Blueprints.class);
        ItemRegistry items = ctx.get(ItemRegistry.class);
        CacheDrops cacheDrops = new CacheDrops(ctx.config().caches());
        int maxLevel = Math.max(1, ctx.plugin().getConfig().getInt("unlock-tree.max-level"));
        ctx.provide(
                JobUnlockSource.class,
                new JobUnlockSource(job -> JobUnlocks.build(
                        job,
                        recipes.all(),
                        ctx.config().blueprints().milestones(),
                        blueprints::find,
                        cacheDrops::milestone,
                        items::get,
                        maxLevel)));
    }
}
