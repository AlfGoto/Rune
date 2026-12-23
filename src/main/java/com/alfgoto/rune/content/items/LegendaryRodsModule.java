package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.finds.FishingFindsModule;
import com.alfgoto.rune.content.jobs.FishingJobModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.blueprints.Blueprint;
import com.alfgoto.rune.gameplay.blueprints.Blueprints;
import com.alfgoto.rune.gameplay.blueprints.BlueprintsModule;
import com.alfgoto.rune.gameplay.crafting.CraftingModule;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.Ingredient;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.fishing.FishingStatsModule;
import com.alfgoto.rune.gameplay.fishing.LavaFishingModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;

/**
 * The two Legendary rods (docs/jobs/fishing/legendary-rods.md): Tidecaller (Swift, Lucky and Bountiful) and
 * Worldfisher (all 4 lines, water and lava). Each is made from the Epic rods of its lines and keeps their bonuses, and
 * each needs its Blueprint, which is fished up. Numbers: {@code config/legendary_rods.yml}.
 */
@AutoService(RuneModule.class)
public final class LegendaryRodsModule implements RuneModule {

    private static final String TIDECALLER = "tidecaller";
    private static final String WORLDFISHER = "worldfisher";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class,
                CraftingModule.class,
                BlueprintsModule.class,
                CoreItemsModule.class,
                FishingFindsModule.class,
                FishingJobModule.class,
                FishingStatsModule.class,
                LavaFishingModule.class,
                SwiftRodsModule.class,
                LuckyRodsModule.class,
                BountifulRodsModule.class,
                MagmaRodsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        Ingredient hook = Ingredient.rune("golden_hook");
        Ingredient core = Ingredient.rune("legendary_core");
        Ingredient netherite = Ingredient.vanilla(Material.NETHERITE_BLOCK);
        Ingredient beacon = Ingredient.vanilla(Material.BEACON);
        Ingredient sea = Ingredient.vanilla(Material.HEART_OF_THE_SEA);
        Ingredient swift = Ingredient.rune("stormreel_rod");
        Ingredient lucky = Ingredient.rune("moonlit_rod");
        Ingredient bountiful = Ingredient.rune("maelstrom_rod");

        double speed = number(ctx, TIDECALLER, "bite_speed_percent");
        double luck = number(ctx, TIDECALLER, "fishing_luck_percent");
        double chance = number(ctx, TIDECALLER, "extra_catch_percent");
        rod(ctx, TIDECALLER, ToolSpec.DEFAULT
                        .withTrait(TIDECALLER, 0,
                                TraitBinding.always(FishingStatsModule.BITE_SPEED, speed),
                                TraitBinding.always(FishingStatsModule.LUCK, luck),
                                TraitBinding.always(FishingStatsModule.EXTRA_CATCH, chance))
                        .described("speed", speed)
                        .described("luck", luck)
                        .described("chance", chance),
                List.of("NHN", "SLB", "ECO"), Map.of(
                        'N', netherite,
                        'H', hook,
                        'S', swift,
                        'L', lucky,
                        'B', bountiful,
                        'E', beacon,
                        'C', core,
                        'O', sea));

        double worldSpeed = number(ctx, WORLDFISHER, "bite_speed_percent");
        double worldLuck = number(ctx, WORLDFISHER, "fishing_luck_percent");
        double worldChance = number(ctx, WORLDFISHER, "extra_catch_percent");
        double lavaLuck = number(ctx, WORLDFISHER, "lava_luck_percent");
        rod(ctx, WORLDFISHER, ToolSpec.DEFAULT
                        .withTrait(WORLDFISHER, 0,
                                TraitBinding.always(FishingStatsModule.BITE_SPEED, worldSpeed),
                                TraitBinding.always(FishingStatsModule.LUCK, worldLuck),
                                TraitBinding.always(FishingStatsModule.EXTRA_CATCH, worldChance),
                                TraitBinding.always(LavaFishingModule.EFFECT, 1),
                                TraitBinding.always(FishingStatsModule.LAVA_LUCK, lavaLuck))
                        .described("speed", worldSpeed)
                        .described("luck", worldLuck)
                        .described("chance", worldChance),
                List.of("NHE", "SLB", "OCM"), Map.of(
                        'N', netherite,
                        'H', hook,
                        'E', beacon,
                        'S', swift,
                        'L', lucky,
                        'B', bountiful,
                        'O', sea,
                        'C', core,
                        'M', Ingredient.rune("inferno_rod")));
    }

    private static double number(RuneContext ctx, String id, String key) {
        return ctx.config().traitNumber(id, key);
    }

    /** The rod, its Blueprint recipe and its Blueprint. */
    private static void rod(
            RuneContext ctx, String id, ToolSpec spec, List<String> shape, Map<Character, Ingredient> ingredients) {
        ctx.get(ItemRegistry.class)
                .register(RuneItem.tool(id, Rarity.LEGENDARY, ToolKind.FISHING_ROD, id, spec));
        ctx.get(RecipeBook.class)
                .register(CraftingRecipe.blueprint(id, FishingJobModule.FISHING, id, 1, shape, ingredients));
        ctx.get(Blueprints.class).register(new Blueprint(id));
    }
}
