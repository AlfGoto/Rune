package com.alfgoto.rune.content.rewards;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.fishing.SizedFish;
import com.alfgoto.rune.gameplay.fishing.SizedFishModule;
import com.alfgoto.rune.gameplay.fishing.SpotFamily;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.Material;

/** The water fish (docs/jobs/fishing.md, "Fish"), with the vanilla catch odds. One line per kind. */
@AutoService(RuneModule.class)
public final class FishContentModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(SizedFishModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        SizedFish fish = ctx.get(SizedFish.class);
        Set<SpotFamily> water = Set.of(SpotFamily.OCEAN, SpotFamily.CAVE);
        fish.add("cod", Material.COD, 60, water);
        fish.add("salmon", Material.SALMON, 25, water);
        fish.add("pufferfish", Material.PUFFERFISH, 13, water);
        fish.add("tropical_fish", Material.TROPICAL_FISH, 2, water);
    }
}
