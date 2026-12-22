package com.alfgoto.rune.gameplay.fishing;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.rewards.LootRoller;
import com.alfgoto.rune.gameplay.rewards.RewardsModule;
import com.google.auto.service.AutoService;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.random.RandomGenerator;

/** The {@link FishingLoot} service (empty: content fills it) and the listener that gives it out on each catch. */
@AutoService(RuneModule.class)
public final class FishingLootModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RewardsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        Map<FishingLoot.Kind, Double> odds = new EnumMap<>(FishingLoot.Kind.class);
        for (FishingLoot.Kind kind : FishingLoot.Kind.values()) {
            odds.put(kind, ctx.plugin().getConfig().getDouble("fishing.loot.kinds." + kind.id()));
        }
        FishingLoot loot = ctx.provide(FishingLoot.class, new FishingLoot(ctx.get(LootRoller.class), odds));
        ctx.listen(new FishingCatchListener(
                loot, RandomGenerator.getDefault(), CatchXpListener.familyKey(ctx.plugin())));
    }
}
