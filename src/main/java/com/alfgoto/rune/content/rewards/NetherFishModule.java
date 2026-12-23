package com.alfgoto.rune.content.rewards;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.fishing.SizedFish;
import com.alfgoto.rune.gameplay.fishing.SizedFishModule;
import com.alfgoto.rune.gameplay.fishing.SpotFamily;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.potion.PotionEffectType;

/**
 * The fish of the Nether family (docs/jobs/fishing.md, "Fish"): the only fish that come from lava, and they come
 * from nowhere else. One line per kind.
 */
@AutoService(RuneModule.class)
public final class NetherFishModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(SizedFishModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        SizedFish fish = ctx.get(SizedFish.class);
        Set<SpotFamily> lava = Set.of(SpotFamily.NETHER);
        // Paper base: a raw lava fish cannot be eaten, nor cooked into a vanilla fish. Cooked, it is a cooked cod.
        fish.add("magma_fish", Material.PAPER, 60, lava, PotionEffectType.FIRE_RESISTANCE);
        fish.add("ghostray", Material.PAPER, 25, lava, PotionEffectType.SLOW_FALLING);
        fish.add("bone_pike", Material.PAPER, 15, lava, PotionEffectType.HEALTH_BOOST);
    }
}
