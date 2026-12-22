package com.alfgoto.rune.gameplay.fishing;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.google.auto.service.AutoService;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

/** The {@link SizedFish} service (empty: content fills it). Config: {@code fishing.fish-sizes}. */
@AutoService(RuneModule.class)
public final class SizedFishModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(FishingLootModule.class, ItemsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        Map<FishSize, Double> odds = new EnumMap<>(FishSize.class);
        for (FishSize size : FishSize.values()) {
            odds.put(size, ctx.plugin().getConfig().getDouble("fishing.fish-sizes." + size.id()));
        }
        ctx.provide(SizedFish.class, new SizedFish(ctx.get(ItemRegistry.class), ctx.get(FishingLoot.class), odds));
    }
}
