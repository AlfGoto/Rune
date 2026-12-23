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
 * The water fish of one family only: three for the oceans, three for the caves
 * ({@code docs/jobs/fishing/family-fish.md}). Weights: {@code fishing.family-fish} in config.yml.
 */
@AutoService(RuneModule.class)
public final class FamilyFishModule implements RuneModule {

    private static final String WEIGHTS = "fishing.family-fish.";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(SizedFishModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        add(ctx, "tuna", SpotFamily.OCEAN, PotionEffectType.STRENGTH);
        add(ctx, "flying_fish", SpotFamily.OCEAN, PotionEffectType.JUMP_BOOST);
        add(ctx, "sailfish", SpotFamily.OCEAN, PotionEffectType.DOLPHINS_GRACE);
        add(ctx, "glowfin", SpotFamily.CAVE, PotionEffectType.NIGHT_VISION);
        add(ctx, "crystal_blindfish", SpotFamily.CAVE, PotionEffectType.HASTE);
        add(ctx, "mosscarp", SpotFamily.CAVE, PotionEffectType.ABSORPTION);
    }

    /** A new fish is a vanilla cod for vanilla uses, with its own look. */
    private static void add(RuneContext ctx, String kind, SpotFamily family, PotionEffectType effect) {
        String path = WEIGHTS + kind;
        double weight = ctx.plugin().getConfig().getDouble(path);
        if (weight <= 0) {
            throw new IllegalStateException("Missing config.yml key: " + path);
        }
        ctx.get(SizedFish.class).add(kind, Material.COD, weight, Set.of(family), effect);
    }
}
