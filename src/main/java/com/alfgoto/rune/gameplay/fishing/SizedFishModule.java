package com.alfgoto.rune.gameplay.fishing;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** The {@link SizedFish} service (empty: content fills it). Config: {@code fishing.fish-sizes}, {@code cooked-fish}. */
@AutoService(RuneModule.class)
public final class SizedFishModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(FishingLootModule.class, ItemsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        Map<FishSize, Double> odds = new EnumMap<>(FishSize.class);
        Map<Rarity, SizedFish.Strength> strengths = new EnumMap<>(Rarity.class);
        for (FishSize size : FishSize.values()) {
            odds.put(size, ctx.plugin().getConfig().getDouble("fishing.fish-sizes." + size.id()));
            String path = "fishing.cooked-fish.strength." + size.rarity().name().toLowerCase(Locale.ROOT) + ".";
            strengths.put(
                    size.rarity(),
                    new SizedFish.Strength(
                            ctx.plugin().getConfig().getInt(path + "level"),
                            ctx.plugin().getConfig().getInt(path + "seconds")));
        }
        ctx.provide(
                SizedFish.class,
                new SizedFish(ctx.get(ItemRegistry.class), ctx.get(FishingLoot.class), odds, strengths));
    }
}
