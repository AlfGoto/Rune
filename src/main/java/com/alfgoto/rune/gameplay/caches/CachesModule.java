package com.alfgoto.rune.gameplay.caches;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.Triggers;
import com.alfgoto.rune.foundations.triggers.TriggersModule;
import com.alfgoto.rune.gameplay.items.GiveSubcommand;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.jobs.JobsModule;
import com.alfgoto.rune.gameplay.rewards.LootRoller;
import com.alfgoto.rune.gameplay.rewards.LootTableRegistry;
import com.alfgoto.rune.gameplay.rewards.RewardsModule;
import com.alfgoto.rune.gameplay.runes.IndestructibleItems;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.google.auto.service.AutoService;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/** Rune Caches: opens Caches (the items are in {@code CoreCachesModule}) on right-click and adds {@code /rune give cache}. */
@AutoService(RuneModule.class)
public final class CachesModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, RewardsModule.class, JobsModule.class, RunesModule.class, ActiveEffectsModule.class, TriggersModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ItemRegistry items = ctx.get(ItemRegistry.class);
        Caches caches = ctx.provide(
                Caches.class,
                new Caches(
                        ctx.plugin(),
                        items,
                        ctx.get(LootTableRegistry.class),
                        ctx.get(LootRoller.class),
                        ThreadLocalRandom.current()));
        ctx.get(GiveSubcommand.class).addVariant(new GiveCacheVariant(caches, ctx.get(JobRegistry.class)));
        ctx.get(IndestructibleItems.class).protect(stack -> caches.rarityOf(stack).isPresent());
        ctx.get(Triggers.class).addOffHandItem(stack -> caches.rarityOf(stack).isPresent());
        ctx.listen(new CacheListener(caches));
        CacheDrops cacheDrops = ctx.provide(CacheDrops.class, new CacheDrops(ctx.config().caches()));
        CacheDropListener drops = new CacheDropListener(
                caches,
                cacheDrops,
                () -> ThreadLocalRandom.current().nextDouble(),
                items,
                ctx.get(ActiveEffects.class));
        ctx.listen(drops);
        ctx.get(JobProgress.class).addLevelListener(drops);
    }
}
