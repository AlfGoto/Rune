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
 * The Lucky rods (docs/jobs/fishing/lucky-rods.md): better Rarity odds on everything. Each one is an Upgrade of the
 * one before, and each needs its Blueprint, which is fished up. Numbers: {@code config/lucky_rods.yml}.
 */
@AutoService(RuneModule.class)
public final class LuckyRodsModule implements RuneModule {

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
        Ingredient scale = Ingredient.rune("glowing_scale");
        Ingredient plate = Ingredient.rune("abyssal_plate");

        rod(ctx, "clover_rod", Rarity.COMMON, List.of("LLL", " R "), Map.of(
                'L', Ingredient.vanilla(Material.LILY_PAD),
                'R', Ingredient.vanilla(Material.FISHING_ROD)));
        rod(ctx, "charm_rod", Rarity.UNCOMMON, List.of("GEG", "HR "), Map.of(
                'G', Ingredient.vanilla(Material.GOLD_INGOT),
                'E', Ingredient.vanilla(Material.EMERALD),
                'H', Ingredient.rune("reinforced_handle"),
                'R', Ingredient.rune("clover_rod")));
        rod(ctx, "pearl_rod", Rarity.RARE, List.of("BGS", " R "), Map.of(
                'B', pearl,
                'G', Ingredient.rune("gem_setting"),
                'S', scale,
                'R', Ingredient.rune("charm_rod")));
        rod(ctx, "moonlit_rod", Rarity.EPIC, List.of("BCS", "PRP", "S B"), Map.of(
                'B', pearl,
                'C', Ingredient.vanilla(Material.CLOCK),
                'S', scale,
                'P', plate,
                'R', Ingredient.rune("pearl_rod")));
    }

    /** The rod, its Blueprint recipe and its Blueprint. */
    private static void rod(
            RuneContext ctx, String id, Rarity rarity, List<String> shape, Map<Character, Ingredient> ingredients) {
        double luck = ctx.config().traitNumber(id, "fishing_luck_percent");
        ctx.get(ItemRegistry.class)
                .register(RuneItem.tool(id, rarity, ToolKind.FISHING_ROD, id,
                        ToolSpec.DEFAULT
                                .withTrait(id, 0, TraitBinding.always(FishingStatsModule.LUCK, luck))
                                .described("luck", luck)));
        ctx.get(RecipeBook.class)
                .register(CraftingRecipe.blueprint(id, FishingJobModule.FISHING, id, 1, shape, ingredients));
        ctx.get(Blueprints.class).register(new Blueprint(id));
    }
}
