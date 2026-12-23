package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.crafting.CoreCraftingModule;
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
 * The Swift rods (docs/jobs/fishing/swift-rods.md): fish bite much faster. Each one is an Upgrade of the one before,
 * and each needs its Blueprint, which is fished up. Numbers: {@code config/swift_rods.yml}.
 */
@AutoService(RuneModule.class)
public final class SwiftRodsModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class,
                CraftingModule.class,
                BlueprintsModule.class,
                CoreCraftingModule.class,
                FishingFindsModule.class,
                FishingJobModule.class,
                FishingStatsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        Ingredient pearl = Ingredient.rune("black_pearl");

        rod(ctx, "reed_rod", Rarity.COMMON, List.of("CCC", " R "), Map.of(
                'C', Ingredient.vanilla(Material.SUGAR_CANE),
                'R', Ingredient.vanilla(Material.FISHING_ROD)));
        rod(ctx, "minnow_rod", Rarity.UNCOMMON, List.of("PPP", "HR "), Map.of(
                'P', Ingredient.vanilla(Material.PRISMARINE_SHARD),
                'H', Ingredient.rune("reinforced_handle"),
                'R', Ingredient.rune("reed_rod")));
        rod(ctx, "kingfisher_rod", Rarity.RARE, List.of("BGB", " R "), Map.of(
                'B', pearl,
                'G', Ingredient.rune("gem_setting"),
                'R', Ingredient.rune("minnow_rod")));
        rod(ctx, "stormreel_rod", Rarity.EPIC, List.of("BLB", "PRP", " B "), Map.of(
                'B', pearl,
                'L', Ingredient.vanilla(Material.LIGHTNING_ROD),
                'P', Ingredient.rune("abyssal_plate"),
                'R', Ingredient.rune("kingfisher_rod")));
    }

    /** The rod, its Blueprint recipe and its Blueprint. */
    private static void rod(
            RuneContext ctx, String id, Rarity rarity, List<String> shape, Map<Character, Ingredient> ingredients) {
        double speed = ctx.config().traitNumber(id, "bite_speed_percent");
        ctx.get(ItemRegistry.class)
                .register(RuneItem.tool(id, rarity, ToolKind.FISHING_ROD, id,
                        ToolSpec.DEFAULT
                                .withTrait(id, 0, TraitBinding.always(FishingStatsModule.BITE_SPEED, speed))
                                .described("speed", speed)));
        ctx.get(RecipeBook.class)
                .register(CraftingRecipe.blueprint(id, FishingJobModule.FISHING, id, 1, shape, ingredients));
        ctx.get(Blueprints.class).register(new Blueprint(id));
    }
}
