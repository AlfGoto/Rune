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
 * The Bountiful rods (docs/jobs/fishing/bountiful-rods.md): a chance of 2 or 3 catches at once. Each one is an Upgrade
 * of the one before, and each needs its Blueprint, which is fished up. Numbers: {@code config/bountiful_rods.yml}.
 */
@AutoService(RuneModule.class)
public final class BountifulRodsModule implements RuneModule {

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
        Ingredient scale = Ingredient.rune("glowing_scale");

        rod(ctx, "twin_rod", Rarity.COMMON, List.of("SSS", " R "), Map.of(
                'S', Ingredient.vanilla(Material.STRING),
                'R', Ingredient.vanilla(Material.FISHING_ROD)));
        rod(ctx, "trawler_rod", Rarity.UNCOMMON, List.of("L L", "HR "), Map.of(
                'L', Ingredient.vanilla(Material.LEAD),
                'H', Ingredient.rune("reinforced_handle"),
                'R', Ingredient.rune("twin_rod")));
        rod(ctx, "shoal_rod", Rarity.RARE, List.of("SGS", " R "), Map.of(
                'S', scale,
                'G', Ingredient.rune("gem_setting"),
                'R', Ingredient.rune("trawler_rod")));
        rod(ctx, "maelstrom_rod", Rarity.EPIC, List.of("SNS", "PRP", " S "), Map.of(
                'S', scale,
                'N', Ingredient.vanilla(Material.NAUTILUS_SHELL),
                'P', Ingredient.rune("abyssal_plate"),
                'R', Ingredient.rune("shoal_rod")));
    }

    /** The rod, its Blueprint recipe and its Blueprint. */
    private static void rod(
            RuneContext ctx, String id, Rarity rarity, List<String> shape, Map<Character, Ingredient> ingredients) {
        double chance = ctx.config().traitNumber(id, "extra_catch_percent");
        ctx.get(ItemRegistry.class)
                .register(RuneItem.tool(id, rarity, ToolKind.FISHING_ROD, id,
                        ToolSpec.DEFAULT
                                .withTrait(id, 0, TraitBinding.always(FishingStatsModule.EXTRA_CATCH, chance))
                                .described("chance", chance)));
        ctx.get(RecipeBook.class)
                .register(CraftingRecipe.blueprint(id, FishingJobModule.FISHING, id, 1, shape, ingredients));
        ctx.get(Blueprints.class).register(new Blueprint(id));
    }
}
