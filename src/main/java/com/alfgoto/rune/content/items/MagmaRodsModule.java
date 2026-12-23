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
 * The Magma rods (docs/jobs/fishing/magma-rods.md): they fish in lava, with better odds there. Each one is an Upgrade
 * of the one before, and each needs its Blueprint, which is fished up. Numbers: {@code config/magma_rods.yml}.
 */
@AutoService(RuneModule.class)
public final class MagmaRodsModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class,
                CraftingModule.class,
                BlueprintsModule.class,
                CoreCraftingModule.class,
                FishingFindsModule.class,
                FishingJobModule.class,
                FishingStatsModule.class,
                LavaFishingModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        Ingredient magma = Ingredient.vanilla(Material.MAGMA_BLOCK);
        Ingredient blazeRod = Ingredient.vanilla(Material.BLAZE_ROD);
        Ingredient scale = Ingredient.rune("ember_scale");

        // No Ember Scale here: a player cannot fish in lava without this rod.
        rod(ctx, "basalt_rod", Rarity.COMMON, List.of("MBM", " R "), Map.of(
                'M', magma,
                'B', blazeRod,
                'R', Ingredient.vanilla(Material.FISHING_ROD)));
        rod(ctx, "ember_rod", Rarity.UNCOMMON, List.of("BMB", "HR "), Map.of(
                'M', magma,
                'B', blazeRod,
                'H', Ingredient.rune("reinforced_handle"),
                'R', Ingredient.rune("basalt_rod")));
        rod(ctx, "firebrand_rod", Rarity.RARE, List.of("SGS", " R "), Map.of(
                'S', scale,
                'G', Ingredient.rune("gem_setting"),
                'R', Ingredient.rune("ember_rod")));
        rod(ctx, "inferno_rod", Rarity.EPIC, List.of("SLS", "PRP", " S "), Map.of(
                'S', scale,
                'L', Ingredient.vanilla(Material.GHAST_TEAR),
                'P', Ingredient.rune("abyssal_plate"),
                'R', Ingredient.rune("firebrand_rod")));
    }

    /** The rod, its Blueprint recipe and its Blueprint. */
    private static void rod(
            RuneContext ctx, String id, Rarity rarity, List<String> shape, Map<Character, Ingredient> ingredients) {
        double luck = ctx.config().traitNumber(id, "lava_luck_percent");
        ctx.get(ItemRegistry.class)
                .register(RuneItem.tool(id, rarity, ToolKind.FISHING_ROD, id,
                        ToolSpec.DEFAULT
                                .withTrait(
                                        id,
                                        0,
                                        TraitBinding.always(LavaFishingModule.EFFECT, 1),
                                        TraitBinding.always(FishingStatsModule.LAVA_LUCK, luck))
                                .described("luck", luck)));
        ctx.get(RecipeBook.class)
                .register(CraftingRecipe.blueprint(id, FishingJobModule.FISHING, id, 1, shape, ingredients));
        ctx.get(Blueprints.class).register(new Blueprint(id));
    }
}
