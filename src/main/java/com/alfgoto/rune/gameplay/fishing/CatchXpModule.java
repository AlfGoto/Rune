package com.alfgoto.rune.gameplay.fishing;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.jobs.JobsModule;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.NamespacedKey;

/** Job XP for catches (Fishing). Config: {@code fishing.xp}, {@code fishing.junk-items}, {@code fishing.junk-ids}. */
@AutoService(RuneModule.class)
public final class CatchXpModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(FishingSpotsModule.class, JobsModule.class, ItemsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ItemRegistry items = ctx.get(ItemRegistry.class);
        ctx.listen(new CatchXpListener(
                ctx.get(FishingSpots.class),
                CatchSettings.load(ctx.plugin().getConfig()),
                items::of,
                ctx.get(JobRegistry.class),
                ctx.get(JobProgress.class),
                new NamespacedKey(ctx.plugin(), "spot_family")));
    }
}
