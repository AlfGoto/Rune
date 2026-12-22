package com.alfgoto.rune.content.rewards;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.fishing.SizedFish;
import com.alfgoto.rune.gameplay.fishing.SizedFishModule;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.Material;

/** The kinds of fish (docs/jobs/fishing.md, "Fish"), with the vanilla catch odds. One line per kind. */
@AutoService(RuneModule.class)
public final class FishContentModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(SizedFishModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        SizedFish fish = ctx.get(SizedFish.class);
        fish.add("cod", Material.COD, 60);
        fish.add("salmon", Material.SALMON, 25);
        fish.add("pufferfish", Material.PUFFERFISH, 13);
        fish.add("tropical_fish", Material.TROPICAL_FISH, 2);
    }
}
